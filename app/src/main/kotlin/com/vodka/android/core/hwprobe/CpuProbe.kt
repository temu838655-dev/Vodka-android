package com.vodka.android.core.hwprobe

import android.os.Build
import android.os.Process
import android.system.Os
import android.system.OsConstants
import com.vodka.android.core.model.CpuCore
import com.vodka.android.core.model.CpuNames
import com.vodka.android.core.model.CpuReport
import java.io.File
import java.io.IOException
import java.util.Locale

internal data class ParsedCore(
    val index: Int,
    val implementer: Int?,
    val part: Int?,
    val features: List<String>,
)

object CpuProbe {
    private const val CPUINFO_PATH = "/proc/cpuinfo"

    fun read(): CpuReport {
        val logical = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val parsed = parseCpuInfo(readTextOrNull(CPUINFO_PATH).orEmpty())

        val features = linkedSetOf<String>()
        parsed.forEach { features.addAll(it.features) }

        val byIndex = parsed.associateBy { it.index }
        val count = maxOf(logical, (parsed.maxOfOrNull { it.index } ?: -1) + 1)
        val cores = (0 until count).map { index ->
            val core = byIndex[index]
            CpuCore(
                index = index,
                implementer = core?.implementer,
                part = core?.part,
                microarchitecture = CpuNames.lookup(core?.implementer, core?.part),
                maxFreqKHz = readLongOrNull("/sys/devices/system/cpu/cpu$index/cpufreq/cpuinfo_max_freq"),
            )
        }

        val abis = Build.SUPPORTED_ABIS.toList()
        return CpuReport(
            supportedAbis = abis,
            primaryAbi = abis.firstOrNull().orEmpty(),
            appProcessIs64Bit = Process.is64Bit(),
            logicalCores = logical,
            pageSizeBytes = readPageSize(),
            cores = cores,
            features = features.toList(),
        )
    }

    /** Current frequency of every readable core, in kHz. Empty when the kernel hides cpufreq from apps. */
    fun readCurrentFrequenciesKHz(coreCount: Int): List<Long> =
        (0 until coreCount).mapNotNull { index ->
            readLongOrNull("/sys/devices/system/cpu/cpu$index/cpufreq/scaling_cur_freq")
        }

    internal fun parseCpuInfo(text: String): List<ParsedCore> {
        val result = mutableListOf<ParsedCore>()
        var index: Int? = null
        var implementer: Int? = null
        var part: Int? = null
        var features: List<String> = emptyList()

        fun flush() {
            val current = index
            if (current != null) {
                result += ParsedCore(current, implementer, part, features)
            }
            index = null
            implementer = null
            part = null
            features = emptyList()
        }

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) {
                flush()
                continue
            }
            val separator = line.indexOf(':')
            if (separator < 0) continue
            val key = line.substring(0, separator).trim().lowercase(Locale.ROOT)
            val value = line.substring(separator + 1).trim()
            when (key) {
                "processor" -> {
                    flush()
                    index = value.toIntOrNull()
                }
                "cpu implementer" -> implementer = parseHex(value)
                "cpu part" -> part = parseHex(value)
                "features" -> features = value.split(' ').filter { it.isNotEmpty() }
            }
        }
        flush()
        return result
    }

    private fun parseHex(value: String): Int? =
        value.trim().lowercase(Locale.ROOT).removePrefix("0x").toIntOrNull(16)

    private fun readPageSize(): Long? = try {
        Os.sysconf(OsConstants._SC_PAGESIZE)
    } catch (e: Exception) {
        null
    }

    private fun readTextOrNull(path: String): String? = try {
        File(path).readText()
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }

    private fun readLongOrNull(path: String): Long? = readTextOrNull(path)?.trim()?.toLongOrNull()
}
