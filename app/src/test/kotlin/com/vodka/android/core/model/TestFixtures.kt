package com.vodka.android.core.model

internal const val GIB: Long = 1024L * 1024L * 1024L
internal const val MIB: Long = 1024L * 1024L

internal fun fixtureCpu(
    abis: List<String> = listOf("arm64-v8a", "armeabi-v7a"),
    cores: Int = 8,
    maxFreqKHz: Long? = 3_000_000L,
    features: List<String> = listOf("fp", "asimd", "aes", "crc32"),
    implementer: Int? = null,
    part: Int? = null,
): CpuReport = CpuReport(
    supportedAbis = abis,
    primaryAbi = abis.firstOrNull().orEmpty(),
    appProcessIs64Bit = true,
    logicalCores = cores,
    pageSizeBytes = 4096L,
    cores = (0 until cores).map { CpuCore(index = it, implementer = implementer, part = part, maxFreqKHz = maxFreqKHz) },
    features = features,
)

internal fun fixtureMemory(totalBytes: Long = 12L * GIB, availableBytes: Long = 6L * GIB): MemoryReport =
    MemoryReport(
        totalBytes = totalBytes,
        availableBytes = availableBytes,
        lowMemoryThresholdBytes = 400L * MIB,
        isLowMemory = false,
        memoryClassMb = 256,
        largeMemoryClassMb = 512,
        isLowRamDevice = false,
        maxHeapBytes = 512L * MIB,
    )

internal fun fixtureDevice(
    name: String = "Test GPU",
    deviceType: Int = 1,
    apiVersion: Long = VulkanVersion.pack(1, 3, 0),
    heaps: List<VulkanHeap> = listOf(VulkanHeap(sizeBytes = 8L * GIB, deviceLocal = true)),
): VulkanDevice = VulkanDevice(
    name = name,
    deviceType = deviceType,
    vendorId = 0x13B5L,
    deviceId = 1L,
    apiVersion = apiVersion,
    driverVersion = 1L,
    memoryHeaps = heaps,
)

internal fun fixtureGpu(
    status: VulkanProbeStatus = VulkanProbeStatus.OK,
    devices: List<VulkanDevice> = listOf(fixtureDevice()),
): GpuReport = GpuReport(
    probeStatus = status,
    vulkan = VulkanReport(
        probeVersion = 1,
        status = when (status) {
            VulkanProbeStatus.OK -> "ok"
            VulkanProbeStatus.UNAVAILABLE -> "unavailable"
            else -> "error"
        },
        instanceVersion = VulkanVersion.pack(1, 3, 0),
        devices = if (status == VulkanProbeStatus.OK) devices else emptyList(),
    ),
)

internal fun fixtureThermal(status: ThermalStatus? = ThermalStatus.NONE): ThermalReport =
    ThermalReport(thermalStatus = status)

internal fun fixtureDeviceInfo(): DeviceInfo = DeviceInfo(
    manufacturer = "Test",
    brand = "Test",
    model = "T-1",
    device = "t1",
    hardware = "testhw",
    board = "testboard",
    androidRelease = "15",
    sdkInt = 35,
    display = DisplayInfo(widthPx = 1080, heightPx = 2400, densityDpi = 420, refreshRateHz = 120f),
)
