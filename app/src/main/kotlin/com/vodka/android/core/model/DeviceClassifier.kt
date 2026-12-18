package com.vodka.android.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeviceTier { LOW_END, MID_RANGE, HIGH_END, UNDETERMINED }

/**
 * Four honest verification states. Only UNVERIFIED and MEETS_APP_REQUIREMENTS can be produced by the
 * classifier today; the other two need an experimental runtime and game tests that do not exist yet.
 */
@Serializable
enum class VerificationState {
    UNVERIFIED,
    MEETS_APP_REQUIREMENTS,
    EXPERIMENTAL_RUNTIME_CAPABLE,
    PASSED_GAME_TESTS,
}

@Serializable
enum class Factor {
    CPU,
    GPU,
    RAM,
    VULKAN,
    DRIVER_STABILITY,
    MEMORY_BUDGET,
    THERMAL,
    SUSTAINED_PERFORMANCE,
}

@Serializable
enum class FactorLevel { LOW, MID, HIGH, UNMEASURED }

@Serializable
enum class RequirementId { ARM64_ABI, VULKAN_AVAILABLE, VULKAN_1_1, HARDWARE_GPU, RAM_MINIMUM }

@Serializable
data class FactorAssessment(val factor: Factor, val level: FactorLevel)

/** passed == null means the check could not be evaluated (for example the Vulkan probe failed). */
@Serializable
data class RequirementCheck(val id: RequirementId, val passed: Boolean?)

@Serializable
data class Classification(
    val tier: DeviceTier,
    val verification: VerificationState,
    val factors: List<FactorAssessment>,
    val requirements: List<RequirementCheck>,
    val thermalWarning: Boolean = false,
) {
    val measuredFactorCount: Int
        get() = factors.count { it.level != FactorLevel.UNMEASURED }
}

/** Research thresholds. They are NOT calibrated against real game tests. */
object Thresholds {
    const val GIB: Long = 1024L * 1024L * 1024L

    const val RAM_MIN_BYTES: Long = 7L * GIB / 2
    const val RAM_MID_BYTES: Long = 11L * GIB / 2
    const val RAM_HIGH_BYTES: Long = 11L * GIB

    const val HEAP_MID_BYTES: Long = 3L * GIB
    const val HEAP_HIGH_BYTES: Long = 6L * GIB

    const val CPU_MIN_CORES: Int = 6
    const val CPU_HIGH_CORES: Int = 8
    const val CPU_LOW_MAX_KHZ: Long = 2_000_000L
    const val CPU_HIGH_MIN_KHZ: Long = 2_800_000L
}

object DeviceClassifier {

    fun classify(
        cpu: CpuReport,
        memory: MemoryReport,
        gpu: GpuReport,
        thermal: ThermalReport,
    ): Classification {
        val device = gpu.vulkan.primaryDevice

        val factors = listOf(
            FactorAssessment(Factor.CPU, cpuLevel(cpu)),
            FactorAssessment(Factor.GPU, gpuLevel(gpu, device)),
            FactorAssessment(Factor.RAM, ramLevel(memory)),
            FactorAssessment(Factor.VULKAN, vulkanLevel(gpu, device)),
            FactorAssessment(Factor.DRIVER_STABILITY, FactorLevel.UNMEASURED),
            FactorAssessment(Factor.MEMORY_BUDGET, memoryBudgetLevel(gpu, device, memory)),
            FactorAssessment(Factor.THERMAL, FactorLevel.UNMEASURED),
            FactorAssessment(Factor.SUSTAINED_PERFORMANCE, FactorLevel.UNMEASURED),
        )

        val requirements = requirements(cpu, memory, gpu, device)
        val verification = if (requirements.all { it.passed == true }) {
            VerificationState.MEETS_APP_REQUIREMENTS
        } else {
            VerificationState.UNVERIFIED
        }

        return Classification(
            tier = tierOf(factors),
            verification = verification,
            factors = factors,
            requirements = requirements,
            thermalWarning = thermal.thermalStatus?.isSevereOrWorse == true,
        )
    }

    internal fun tierOf(factors: List<FactorAssessment>): DeviceTier {
        val measured = factors
            .filter { it.factor in TIER_FACTORS && it.level != FactorLevel.UNMEASURED }
            .map { it.level }
        if (measured.isEmpty()) return DeviceTier.UNDETERMINED
        return when (measured.minByOrNull { it.ordinal }) {
            FactorLevel.LOW -> DeviceTier.LOW_END
            FactorLevel.MID -> DeviceTier.MID_RANGE
            FactorLevel.HIGH -> DeviceTier.HIGH_END
            else -> DeviceTier.UNDETERMINED
        }
    }

    internal fun cpuLevel(cpu: CpuReport): FactorLevel {
        if (!cpu.supportsArm64) return FactorLevel.LOW
        if (cpu.logicalCores < Thresholds.CPU_MIN_CORES) return FactorLevel.LOW
        if (hasOnlyInOrderCores(cpu)) return FactorLevel.LOW
        val maxKHz = cpu.maxFreqKHz
        if (maxKHz != null && maxKHz < Thresholds.CPU_LOW_MAX_KHZ) return FactorLevel.LOW
        if (cpu.logicalCores >= Thresholds.CPU_HIGH_CORES && maxKHz != null && maxKHz >= Thresholds.CPU_HIGH_MIN_KHZ) {
            return FactorLevel.HIGH
        }
        return FactorLevel.MID
    }

    /** True only when every core is identified and every one is an in-order ARM core. */
    internal fun hasOnlyInOrderCores(cpu: CpuReport): Boolean =
        cpu.cores.isNotEmpty() && cpu.cores.all { CpuNames.isInOrder(it.implementer, it.part) }

    internal fun ramLevel(memory: MemoryReport): FactorLevel = when {
        memory.totalBytes >= Thresholds.RAM_HIGH_BYTES -> FactorLevel.HIGH
        memory.totalBytes >= Thresholds.RAM_MID_BYTES -> FactorLevel.MID
        else -> FactorLevel.LOW
    }

    internal fun vulkanLevel(gpu: GpuReport, device: VulkanDevice?): FactorLevel {
        if (device != null) {
            return when {
                VulkanVersion.atLeast(device.apiVersion, 1, 3) -> FactorLevel.HIGH
                VulkanVersion.atLeast(device.apiVersion, 1, 1) -> FactorLevel.MID
                else -> FactorLevel.LOW
            }
        }
        return if (gpu.probeStatus == VulkanProbeStatus.UNAVAILABLE) FactorLevel.LOW else FactorLevel.UNMEASURED
    }

    /** Device name alone never raises this level: only a software renderer lowers it. */
    internal fun gpuLevel(gpu: GpuReport, device: VulkanDevice?): FactorLevel {
        if (device != null && device.isSoftwareRenderer) return FactorLevel.LOW
        if (device == null && gpu.probeStatus == VulkanProbeStatus.UNAVAILABLE) return FactorLevel.LOW
        return FactorLevel.UNMEASURED
    }

    /**
     * Phone GPUs share system RAM, so the Vulkan heap size only echoes total RAM. The budget is
     * therefore capped by the RAM level: the same memory is never rated higher as a "GPU budget".
     */
    internal fun memoryBudgetLevel(gpu: GpuReport, device: VulkanDevice?, memory: MemoryReport): FactorLevel {
        val heap = device?.largestDeviceLocalHeapBytes
        if (heap == null) {
            return if (gpu.probeStatus == VulkanProbeStatus.UNAVAILABLE) FactorLevel.LOW else FactorLevel.UNMEASURED
        }
        val heapLevel = when {
            heap >= Thresholds.HEAP_HIGH_BYTES -> FactorLevel.HIGH
            heap >= Thresholds.HEAP_MID_BYTES -> FactorLevel.MID
            else -> FactorLevel.LOW
        }
        val ramLevel = ramLevel(memory)
        return if (ramLevel.ordinal < heapLevel.ordinal) ramLevel else heapLevel
    }

    internal fun requirements(
        cpu: CpuReport,
        memory: MemoryReport,
        gpu: GpuReport,
        device: VulkanDevice?,
    ): List<RequirementCheck> {
        val unavailable = gpu.probeStatus == VulkanProbeStatus.UNAVAILABLE
        val vulkanPresent: Boolean? = when {
            device != null -> true
            unavailable -> false
            else -> null
        }
        val vulkan11: Boolean? = when {
            device != null -> VulkanVersion.atLeast(device.apiVersion, 1, 1)
            unavailable -> false
            else -> null
        }
        val hardwareGpu: Boolean? = when {
            device != null -> !device.isSoftwareRenderer
            unavailable -> false
            else -> null
        }
        return listOf(
            RequirementCheck(RequirementId.ARM64_ABI, cpu.supportsArm64),
            RequirementCheck(RequirementId.VULKAN_AVAILABLE, vulkanPresent),
            RequirementCheck(RequirementId.VULKAN_1_1, vulkan11),
            RequirementCheck(RequirementId.HARDWARE_GPU, hardwareGpu),
            RequirementCheck(RequirementId.RAM_MINIMUM, memory.totalBytes >= Thresholds.RAM_MIN_BYTES),
        )
    }

    private val TIER_FACTORS = setOf(
        Factor.CPU,
        Factor.GPU,
        Factor.RAM,
        Factor.VULKAN,
        Factor.MEMORY_BUDGET,
    )
}
