package com.vodka.android.feature.perf

import android.content.Context
import com.vodka.android.core.hwprobe.CpuProbe
import com.vodka.android.core.hwprobe.MemoryProbe
import com.vodka.android.core.hwprobe.ThermalProbe
import com.vodka.android.core.model.ThermalStatus

data class PerfSample(
    val availableRamMb: Float,
    val batteryTempCelsius: Float?,
    val thermalHeadroom: Float?,
    val thermalStatus: ThermalStatus?,
    val cpuFreqMhz: Float?,
)

/** Reads live system numbers. These are system readings, not a game benchmark. */
class PerfSampler(context: Context) {
    private val appContext = context.applicationContext
    private val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

    fun sample(): PerfSample {
        val availableBytes = MemoryProbe.availableBytes(appContext)
        val thermal = ThermalProbe.read(appContext)
        val maxFreqKHz = CpuProbe.readCurrentFrequenciesKHz(coreCount).maxOrNull()
        return PerfSample(
            availableRamMb = availableBytes / (1024f * 1024f),
            batteryTempCelsius = thermal.batteryTempCelsius,
            thermalHeadroom = thermal.thermalHeadroom,
            thermalStatus = thermal.thermalStatus,
            cpuFreqMhz = maxFreqKHz?.let { it / 1000f },
        )
    }
}
