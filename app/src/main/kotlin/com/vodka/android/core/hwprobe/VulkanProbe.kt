package com.vodka.android.core.hwprobe

import android.content.Context
import com.vodka.android.core.model.VulkanProbeStatus
import com.vodka.android.core.model.VulkanReport
import com.vodka.android.core.report.AppLog
import com.vodka.android.core.report.ReportJson
import kotlinx.serialization.SerializationException

data class VulkanProbeOutcome(
    val status: VulkanProbeStatus,
    val error: String?,
    val report: VulkanReport,
)

/**
 * Runs the native Vulkan probe behind a crash guard: a flag is persisted before the native call and
 * cleared after it. If the process dies inside a driver, the flag stays set and the next launch skips the
 * automatic probe until the user retries it explicitly.
 */
class VulkanProbe(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val previousProbeCrashed: Boolean
        get() = prefs.getBoolean(KEY_PENDING, false)

    fun clearCrashFlag() {
        prefs.edit().putBoolean(KEY_PENDING, false).commit()
    }

    fun run(ignoreCrashFlag: Boolean): VulkanProbeOutcome {
        if (!ignoreCrashFlag && previousProbeCrashed) {
            AppLog.w(TAG, "Skipped Vulkan probe: the previous probe did not finish")
            return VulkanProbeOutcome(
                status = VulkanProbeStatus.SKIPPED_PREVIOUS_CRASH,
                error = "previous probe did not finish",
                report = VulkanReport(status = "skipped"),
            )
        }
        if (!NativeVulkan.isLoaded) {
            AppLog.e(TAG, "libvodka_probe.so could not be loaded")
            return VulkanProbeOutcome(
                status = VulkanProbeStatus.ERROR,
                error = "native library not loaded",
                report = VulkanReport(status = "error", error = "native library not loaded"),
            )
        }

        prefs.edit().putBoolean(KEY_PENDING, true).commit()
        try {
            val json = NativeVulkan.probe()
            val report = ReportJson.parseVulkan(json)
            val status = when (report.status) {
                "ok" -> VulkanProbeStatus.OK
                "unavailable" -> VulkanProbeStatus.UNAVAILABLE
                else -> VulkanProbeStatus.ERROR
            }
            AppLog.i(TAG, "Vulkan probe finished: ${report.status}, devices=${report.devices.size}")
            return VulkanProbeOutcome(status, report.error, report)
        } catch (e: SerializationException) {
            AppLog.e(TAG, "Cannot parse native probe JSON: ${e.message}")
            return VulkanProbeOutcome(
                status = VulkanProbeStatus.ERROR,
                error = "invalid probe output",
                report = VulkanReport(status = "error", error = "invalid probe output"),
            )
        } catch (e: UnsatisfiedLinkError) {
            AppLog.e(TAG, "JNI link error: ${e.message}")
            return VulkanProbeOutcome(
                status = VulkanProbeStatus.ERROR,
                error = "jni link error",
                report = VulkanReport(status = "error", error = "jni link error"),
            )
        } finally {
            prefs.edit().putBoolean(KEY_PENDING, false).commit()
        }
    }

    private companion object {
        const val TAG = "VulkanProbe"
        const val PREFS_NAME = "vodka_probe_guard"
        const val KEY_PENDING = "vulkan_probe_pending"
    }
}
