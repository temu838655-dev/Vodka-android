package com.vodka.android.core.feasibility

import android.content.Context
import com.vodka.android.BuildConfig
import com.vodka.android.core.hwprobe.MemoryProbe
import com.vodka.android.core.report.AppLog
import com.vodka.android.core.report.ReportJson
import kotlinx.serialization.SerializationException

/**
 * Runs the native feasibility probe behind a crash guard: a flag is persisted before the native call and
 * cleared after it, so a process that dies while running the generated code is reported on the next launch.
 */
class FeasibilityRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val previousRunCrashed: Boolean
        get() = prefs.getBoolean(KEY_PENDING, false)

    fun run(): FeasibilityReport {
        AppLog.i(TAG, "Bắt đầu kiểm tra khả thi")
        val memory = MemoryProbe.read(appContext)
        val probe = runNative()
        AppLog.i(TAG, "Kiểm tra khả thi xong: trạng thái ${probe.status}")
        return FeasibilityReport(
            generatedAtEpochMs = System.currentTimeMillis(),
            appVersion = BuildConfig.VERSION_NAME,
            totalRamBytes = memory.totalBytes,
            availableRamBytes = memory.availableBytes,
            probe = probe,
        )
    }

    private fun runNative(): FeasibilityProbe {
        if (!NativeFeasibility.isLoaded) {
            AppLog.e(TAG, "Không nạp được libvodka_probe.so")
            return failed("native library not loaded")
        }
        prefs.edit().putBoolean(KEY_PENDING, true).commit()
        try {
            return ReportJson.parseFeasibility(NativeFeasibility.runChecks())
        } catch (e: SerializationException) {
            AppLog.e(TAG, "Không đọc được JSON của bộ kiểm tra: ${e.message}")
            return failed("invalid probe output")
        } catch (e: UnsatisfiedLinkError) {
            AppLog.e(TAG, "Lỗi liên kết JNI: ${e.message}")
            return failed("jni link error")
        } finally {
            prefs.edit().putBoolean(KEY_PENDING, false).commit()
        }
    }

    private fun failed(reason: String) = FeasibilityProbe(status = "error", error = reason)

    private companion object {
        const val TAG = "Feasibility"
        const val PREFS_NAME = "vodka_probe_guard"
        const val KEY_PENDING = "feasibility_pending"
    }
}
