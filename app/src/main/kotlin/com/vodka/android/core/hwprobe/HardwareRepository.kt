package com.vodka.android.core.hwprobe

import android.content.Context
import com.vodka.android.BuildConfig
import com.vodka.android.core.model.DeviceClassifier
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.report.AppLog

class HardwareRepository(context: Context) {
    private val appContext = context.applicationContext
    private val gpuProbe = GpuProbe(appContext)

    val previousVulkanProbeCrashed: Boolean
        get() = gpuProbe.previousProbeCrashed

    fun clearVulkanCrashFlag() = gpuProbe.clearCrashFlag()

    /** Blocking. Call from a background dispatcher. */
    fun collect(ignoreVulkanCrashFlag: Boolean): DeviceReport {
        AppLog.i(TAG, "Collecting hardware report")
        val device = DeviceInfoProbe.read(appContext)
        val cpu = CpuProbe.read()
        val memory = MemoryProbe.read(appContext)
        val gpu = gpuProbe.read(ignoreVulkanCrashFlag)
        val thermal = ThermalProbe.read(appContext)
        val classification = DeviceClassifier.classify(cpu, memory, gpu, thermal)
        AppLog.i(
            TAG,
            "Report ready: tier=${classification.tier}, verification=${classification.verification}, " +
                "measured=${classification.measuredFactorCount}/${classification.factors.size}",
        )
        return DeviceReport(
            generatedAtEpochMs = System.currentTimeMillis(),
            appVersion = BuildConfig.VERSION_NAME,
            device = device,
            cpu = cpu,
            memory = memory,
            gpu = gpu,
            thermal = thermal,
            classification = classification,
        )
    }

    private companion object {
        const val TAG = "Hardware"
    }
}
