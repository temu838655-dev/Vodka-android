package com.vodka.android.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceClassifierTest {

    private fun classify(
        cpu: CpuReport = fixtureCpu(),
        memory: MemoryReport = fixtureMemory(),
        gpu: GpuReport = fixtureGpu(),
        thermal: ThermalReport = fixtureThermal(),
    ): Classification = DeviceClassifier.classify(cpu, memory, gpu, thermal)

    private fun Classification.level(factor: Factor): FactorLevel =
        factors.first { it.factor == factor }.level

    private fun Classification.requirement(id: RequirementId): Boolean? =
        requirements.first { it.id == id }.passed

    @Test
    fun strongDevice_isHighEnd_andMeetsAppRequirements() {
        val result = classify()
        assertEquals(DeviceTier.HIGH_END, result.tier)
        assertEquals(VerificationState.MEETS_APP_REQUIREMENTS, result.verification)
    }

    @Test
    fun tier_isTheWeakestMeasuredFactor() {
        val result = classify(memory = fixtureMemory(totalBytes = 4L * GIB))
        assertEquals(FactorLevel.LOW, result.level(Factor.RAM))
        assertEquals(FactorLevel.HIGH, result.level(Factor.CPU))
        assertEquals(DeviceTier.LOW_END, result.tier)
    }

    @Test
    fun midRam_withHighEverythingElse_isMidRange() {
        val result = classify(memory = fixtureMemory(totalBytes = 8L * GIB))
        assertEquals(FactorLevel.MID, result.level(Factor.RAM))
        assertEquals(DeviceTier.MID_RANGE, result.tier)
    }

    @Test
    fun unmeasuredFactors_areAlwaysUnmeasured() {
        val result = classify()
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.DRIVER_STABILITY))
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.THERMAL))
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.SUSTAINED_PERFORMANCE))
    }

    @Test
    fun gpuName_neverRaisesTheGpuLevel() {
        val flagship = fixtureGpu(devices = listOf(fixtureDevice(name = "Adreno (TM) 830")))
        val result = classify(gpu = flagship)
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.GPU))
    }

    @Test
    fun softwareRenderer_isLow_andFailsHardwareGpuRequirement() {
        val gpu = fixtureGpu(devices = listOf(fixtureDevice(name = "SwiftShader Device", deviceType = 4)))
        val result = classify(gpu = gpu)
        assertEquals(FactorLevel.LOW, result.level(Factor.GPU))
        assertEquals(false, result.requirement(RequirementId.HARDWARE_GPU))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
        assertEquals(DeviceTier.LOW_END, result.tier)
    }

    @Test
    fun swiftshaderByNameOnly_isStillSoftware() {
        val device = fixtureDevice(name = "Google SwiftShader", deviceType = 1)
        assertTrue(device.isSoftwareRenderer)
    }

    @Test
    fun vulkanUnavailable_isLow_andFailsVulkanRequirements() {
        val result = classify(gpu = fixtureGpu(status = VulkanProbeStatus.UNAVAILABLE))
        assertEquals(FactorLevel.LOW, result.level(Factor.VULKAN))
        assertEquals(FactorLevel.LOW, result.level(Factor.GPU))
        assertEquals(false, result.requirement(RequirementId.VULKAN_AVAILABLE))
        assertEquals(false, result.requirement(RequirementId.VULKAN_1_1))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
    }

    @Test
    fun probeError_isUnmeasured_notFailed_andStaysUnverified() {
        val result = classify(gpu = fixtureGpu(status = VulkanProbeStatus.ERROR))
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.VULKAN))
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.MEMORY_BUDGET))
        assertNull(result.requirement(RequirementId.VULKAN_AVAILABLE))
        assertNull(result.requirement(RequirementId.VULKAN_1_1))
        assertNull(result.requirement(RequirementId.HARDWARE_GPU))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
    }

    @Test
    fun skippedProbe_behavesLikeAnError() {
        val result = classify(gpu = fixtureGpu(status = VulkanProbeStatus.SKIPPED_PREVIOUS_CRASH))
        assertEquals(FactorLevel.UNMEASURED, result.level(Factor.VULKAN))
        assertNull(result.requirement(RequirementId.VULKAN_AVAILABLE))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
    }

    @Test
    fun vulkan10_failsTheVulkan11Requirement() {
        val gpu = fixtureGpu(devices = listOf(fixtureDevice(apiVersion = VulkanVersion.pack(1, 0, 0))))
        val result = classify(gpu = gpu)
        assertEquals(FactorLevel.LOW, result.level(Factor.VULKAN))
        assertEquals(true, result.requirement(RequirementId.VULKAN_AVAILABLE))
        assertEquals(false, result.requirement(RequirementId.VULKAN_1_1))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
    }

    @Test
    fun vulkan11And12_areMid() {
        val v11 = classify(gpu = fixtureGpu(devices = listOf(fixtureDevice(apiVersion = VulkanVersion.pack(1, 1, 0)))))
        val v12 = classify(gpu = fixtureGpu(devices = listOf(fixtureDevice(apiVersion = VulkanVersion.pack(1, 2, 0)))))
        assertEquals(FactorLevel.MID, v11.level(Factor.VULKAN))
        assertEquals(FactorLevel.MID, v12.level(Factor.VULKAN))
    }

    @Test
    fun smallGpuHeap_lowersMemoryBudget_andTier() {
        val heaps = listOf(VulkanHeap(sizeBytes = 2L * GIB, deviceLocal = true))
        val result = classify(gpu = fixtureGpu(devices = listOf(fixtureDevice(heaps = heaps))))
        assertEquals(FactorLevel.LOW, result.level(Factor.MEMORY_BUDGET))
        assertEquals(DeviceTier.LOW_END, result.tier)
    }

    @Test
    fun sharedMemory_budgetIsCappedByRam() {
        val heaps = listOf(VulkanHeap(sizeBytes = 3_900_000_000L, deviceLocal = true))
        val result = classify(
            memory = fixtureMemory(totalBytes = 3_900_000_000L),
            gpu = fixtureGpu(devices = listOf(fixtureDevice(heaps = heaps))),
        )
        assertEquals(FactorLevel.LOW, result.level(Factor.RAM))
        assertEquals(FactorLevel.LOW, result.level(Factor.MEMORY_BUDGET))
    }

    @Test
    fun hostVisibleHeapsAreIgnoredForMemoryBudget() {
        val heaps = listOf(
            VulkanHeap(sizeBytes = 16L * GIB, deviceLocal = false),
            VulkanHeap(sizeBytes = 4L * GIB, deviceLocal = true),
        )
        val result = classify(gpu = fixtureGpu(devices = listOf(fixtureDevice(heaps = heaps))))
        assertEquals(FactorLevel.MID, result.level(Factor.MEMORY_BUDGET))
    }

    @Test
    fun cpuWithoutArm64_isLow_andFailsAbiRequirement() {
        val result = classify(cpu = fixtureCpu(abis = listOf("armeabi-v7a")))
        assertEquals(FactorLevel.LOW, result.level(Factor.CPU))
        assertEquals(false, result.requirement(RequirementId.ARM64_ABI))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
    }

    @Test
    fun cpuLevels_followCoreCountAndFrequency() {
        assertEquals(FactorLevel.LOW, DeviceClassifier.cpuLevel(fixtureCpu(cores = 4)))
        assertEquals(FactorLevel.LOW, DeviceClassifier.cpuLevel(fixtureCpu(cores = 8, maxFreqKHz = 1_800_000L)))
        assertEquals(FactorLevel.MID, DeviceClassifier.cpuLevel(fixtureCpu(cores = 6, maxFreqKHz = 2_400_000L)))
        assertEquals(FactorLevel.MID, DeviceClassifier.cpuLevel(fixtureCpu(cores = 8, maxFreqKHz = 2_400_000L)))
        assertEquals(FactorLevel.HIGH, DeviceClassifier.cpuLevel(fixtureCpu(cores = 8, maxFreqKHz = 3_000_000L)))
    }

    @Test
    fun allInOrderCores_areLow_evenWithEightCoresAndHighClock() {
        val cpu = fixtureCpu(cores = 8, maxFreqKHz = 2_300_000L, implementer = 0x41, part = 0xd03)
        assertTrue(DeviceClassifier.hasOnlyInOrderCores(cpu))
        assertEquals(FactorLevel.LOW, DeviceClassifier.cpuLevel(cpu))
    }

    @Test
    fun anOutOfOrderCore_keepsTheCpuOutOfLow() {
        val little = CpuCore(index = 0, implementer = 0x41, part = 0xd05, maxFreqKHz = 2_000_000L)
        val big = CpuCore(index = 1, implementer = 0x41, part = 0xd0b, maxFreqKHz = 2_800_000L)
        val cpu = fixtureCpu(cores = 8, maxFreqKHz = null).copy(
            cores = List(6) { little.copy(index = it) } + List(2) { big.copy(index = 6 + it) },
        )
        assertFalse(DeviceClassifier.hasOnlyInOrderCores(cpu))
        assertEquals(FactorLevel.HIGH, DeviceClassifier.cpuLevel(cpu))
    }

    @Test
    fun unidentifiedCores_areNotTreatedAsInOrder() {
        val cpu = fixtureCpu(cores = 8, maxFreqKHz = 3_000_000L)
        assertFalse(DeviceClassifier.hasOnlyInOrderCores(cpu))
        assertEquals(FactorLevel.HIGH, DeviceClassifier.cpuLevel(cpu))
    }

    @Test
    fun hiddenCpuFrequency_neverReachesHigh() {
        assertEquals(FactorLevel.MID, DeviceClassifier.cpuLevel(fixtureCpu(cores = 8, maxFreqKHz = null)))
    }

    @Test
    fun ramBelowMinimum_failsTheRamRequirement() {
        val result = classify(memory = fixtureMemory(totalBytes = 3L * GIB))
        assertEquals(false, result.requirement(RequirementId.RAM_MINIMUM))
        assertEquals(VerificationState.UNVERIFIED, result.verification)
    }

    @Test
    fun ramThresholds_areInclusive() {
        assertEquals(true, classify(memory = fixtureMemory(totalBytes = Thresholds.RAM_MIN_BYTES))
            .requirement(RequirementId.RAM_MINIMUM))
        assertEquals(FactorLevel.MID, DeviceClassifier.ramLevel(fixtureMemory(totalBytes = Thresholds.RAM_MID_BYTES)))
        assertEquals(FactorLevel.HIGH, DeviceClassifier.ramLevel(fixtureMemory(totalBytes = Thresholds.RAM_HIGH_BYTES)))
        assertEquals(FactorLevel.LOW, DeviceClassifier.ramLevel(fixtureMemory(totalBytes = Thresholds.RAM_MID_BYTES - 1L)))
    }

    @Test
    fun verification_neverReachesTheRuntimeOrGameTestStates() {
        val states = listOf(
            classify(),
            classify(memory = fixtureMemory(totalBytes = 2L * GIB)),
            classify(gpu = fixtureGpu(status = VulkanProbeStatus.UNAVAILABLE)),
        ).map { it.verification }
        assertFalse(states.contains(VerificationState.EXPERIMENTAL_RUNTIME_CAPABLE))
        assertFalse(states.contains(VerificationState.PASSED_GAME_TESTS))
    }

    @Test
    fun measuredFactorCount_countsOnlyMeasuredFactors() {
        val result = classify()
        assertEquals(
            result.factors.count { it.level != FactorLevel.UNMEASURED },
            result.measuredFactorCount,
        )
        assertTrue(result.measuredFactorCount < result.factors.size)
    }

    @Test
    fun tierOf_withNothingMeasured_isUndetermined() {
        val factors = Factor.values().map { FactorAssessment(it, FactorLevel.UNMEASURED) }
        assertEquals(DeviceTier.UNDETERMINED, DeviceClassifier.tierOf(factors))
    }

    @Test
    fun tierOf_ignoresFactorsOutsideTheTierSet() {
        val factors = listOf(
            FactorAssessment(Factor.RAM, FactorLevel.HIGH),
            FactorAssessment(Factor.THERMAL, FactorLevel.LOW),
        )
        assertEquals(DeviceTier.HIGH_END, DeviceClassifier.tierOf(factors))
    }

    @Test
    fun thermalWarning_followsSeverity() {
        assertFalse(classify(thermal = fixtureThermal(ThermalStatus.MODERATE)).thermalWarning)
        assertTrue(classify(thermal = fixtureThermal(ThermalStatus.SEVERE)).thermalWarning)
        assertTrue(classify(thermal = fixtureThermal(ThermalStatus.SHUTDOWN)).thermalWarning)
        assertFalse(classify(thermal = fixtureThermal(null)).thermalWarning)
    }

    @Test
    fun thermalStatus_doesNotChangeTheTier() {
        val cool = classify(thermal = fixtureThermal(ThermalStatus.NONE))
        val hot = classify(thermal = fixtureThermal(ThermalStatus.CRITICAL))
        assertEquals(cool.tier, hot.tier)
    }

    @Test
    fun thermalStatus_mapsAndroidConstants() {
        assertEquals(ThermalStatus.NONE, ThermalStatus.fromAndroid(0))
        assertEquals(ThermalStatus.SEVERE, ThermalStatus.fromAndroid(3))
        assertEquals(ThermalStatus.SHUTDOWN, ThermalStatus.fromAndroid(6))
        assertEquals(ThermalStatus.UNKNOWN, ThermalStatus.fromAndroid(42))
    }
}
