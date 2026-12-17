package com.vodka.android.core.model

import kotlinx.serialization.Serializable

const val REPORT_NOTICE: String =
    "Bao cao phan cung do duoc tren thiet bi nay. Day khong phai ket qua thu nghiem tro choi " +
        "va khong du doan FPS. Khong chua so serial, IMEI hay ma dinh danh quang cao."

@Serializable
data class DeviceReport(
    val schemaVersion: Int = SCHEMA_VERSION,
    val generatedAtEpochMs: Long,
    val appVersion: String,
    val notice: String = REPORT_NOTICE,
    val device: DeviceInfo,
    val cpu: CpuReport,
    val memory: MemoryReport,
    val gpu: GpuReport,
    val thermal: ThermalReport,
    val classification: Classification,
) {
    companion object {
        const val SCHEMA_VERSION: Int = 1
    }
}

@Serializable
data class DeviceInfo(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val hardware: String,
    val board: String,
    val socManufacturer: String? = null,
    val socModel: String? = null,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String? = null,
    val kernel: String? = null,
    val display: DisplayInfo? = null,
)

@Serializable
data class DisplayInfo(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val refreshRateHz: Float,
)

@Serializable
data class CpuCore(
    val index: Int,
    val implementer: Int? = null,
    val part: Int? = null,
    val microarchitecture: String? = null,
    val maxFreqKHz: Long? = null,
)

@Serializable
data class CpuReport(
    val supportedAbis: List<String>,
    val primaryAbi: String,
    val appProcessIs64Bit: Boolean,
    val logicalCores: Int,
    val pageSizeBytes: Long? = null,
    val cores: List<CpuCore>,
    val features: List<String>,
) {
    val maxFreqKHz: Long?
        get() = cores.mapNotNull { it.maxFreqKHz }.maxOrNull()

    val supportsArm64: Boolean
        get() = supportedAbis.contains(ARM64_ABI)

    fun hasFeature(name: String): Boolean = features.any { it.equals(name, ignoreCase = true) }

    companion object {
        const val ARM64_ABI: String = "arm64-v8a"
    }
}

@Serializable
data class MemoryReport(
    val totalBytes: Long,
    val availableBytes: Long,
    val lowMemoryThresholdBytes: Long,
    val isLowMemory: Boolean,
    val memoryClassMb: Int,
    val largeMemoryClassMb: Int,
    val isLowRamDevice: Boolean,
    val maxHeapBytes: Long,
    val swapTotalBytes: Long? = null,
    val swapFreeBytes: Long? = null,
) {
    val usedBytes: Long
        get() = (totalBytes - availableBytes).coerceAtLeast(0L)

    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Serializable
enum class VulkanProbeStatus {
    OK,
    UNAVAILABLE,
    ERROR,
    SKIPPED_PREVIOUS_CRASH,
}

@Serializable
data class VulkanHeap(
    val sizeBytes: Long,
    val deviceLocal: Boolean,
)

@Serializable
data class VulkanQueueFamily(
    val queueCount: Int,
    val graphics: Boolean,
    val compute: Boolean,
    val transfer: Boolean,
    val sparseBinding: Boolean,
)

@Serializable
data class VulkanDevice(
    val name: String,
    val deviceType: Int,
    val vendorId: Long,
    val deviceId: Long,
    val apiVersion: Long,
    val driverVersion: Long,
    val driverName: String? = null,
    val driverInfo: String? = null,
    val conformanceVersion: String? = null,
    val limits: Map<String, Double> = emptyMap(),
    val features: Map<String, Boolean> = emptyMap(),
    val extensions: List<String> = emptyList(),
    val memoryHeaps: List<VulkanHeap> = emptyList(),
    val memoryTypeCount: Int = 0,
    val queueFamilies: List<VulkanQueueFamily> = emptyList(),
) {
    val isSoftwareRenderer: Boolean
        get() = deviceType == DEVICE_TYPE_CPU ||
            name.contains("swiftshader", ignoreCase = true) ||
            name.contains("llvmpipe", ignoreCase = true)

    val largestDeviceLocalHeapBytes: Long?
        get() = memoryHeaps.filter { it.deviceLocal }.maxOfOrNull { it.sizeBytes }

    companion object {
        const val DEVICE_TYPE_CPU: Int = 4
    }
}

/** Raw result of the native probe (JSON from vulkan_probe.cpp). */
@Serializable
data class VulkanReport(
    val probeVersion: Int = 0,
    val status: String = "error",
    val error: String? = null,
    val instanceVersion: Long = 0L,
    val instanceExtensions: List<String> = emptyList(),
    val devices: List<VulkanDevice> = emptyList(),
) {
    val primaryDevice: VulkanDevice?
        get() = devices.firstOrNull()
}

@Serializable
data class GpuReport(
    val glEsVersion: String? = null,
    val systemVulkanVersion: Long? = null,
    val systemVulkanLevel: Int? = null,
    val systemVulkanCompute: Boolean = false,
    val probeStatus: VulkanProbeStatus,
    val probeError: String? = null,
    val vulkan: VulkanReport,
)

@Serializable
enum class ThermalStatus {
    NONE,
    LIGHT,
    MODERATE,
    SEVERE,
    CRITICAL,
    EMERGENCY,
    SHUTDOWN,
    UNKNOWN,
    ;

    val isSevereOrWorse: Boolean
        get() = this == SEVERE || this == CRITICAL || this == EMERGENCY || this == SHUTDOWN

    companion object {
        /** Maps android.os.PowerManager.THERMAL_STATUS_* (0..6). */
        fun fromAndroid(value: Int): ThermalStatus = when (value) {
            0 -> NONE
            1 -> LIGHT
            2 -> MODERATE
            3 -> SEVERE
            4 -> CRITICAL
            5 -> EMERGENCY
            6 -> SHUTDOWN
            else -> UNKNOWN
        }
    }
}

@Serializable
data class ThermalReport(
    val thermalStatus: ThermalStatus? = null,
    val thermalHeadroom: Float? = null,
    val batteryTempCelsius: Float? = null,
    val batteryLevelPercent: Int? = null,
    val isCharging: Boolean? = null,
    val isPowerSaveMode: Boolean = false,
)
