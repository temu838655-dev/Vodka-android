package com.vodka.android.core.hwprobe

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import com.vodka.android.core.model.DeviceInfo
import com.vodka.android.core.model.DisplayInfo

object DeviceInfoProbe {

    fun read(context: Context): DeviceInfo {
        val socManufacturer: String?
        val socModel: String?
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            socManufacturer = cleanOrNull(Build.SOC_MANUFACTURER)
            socModel = cleanOrNull(Build.SOC_MODEL)
        } else {
            socManufacturer = null
            socModel = null
        }
        return DeviceInfo(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            socManufacturer = socManufacturer,
            socModel = socModel,
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = cleanOrNull(Build.VERSION.SECURITY_PATCH),
            kernel = cleanOrNull(System.getProperty("os.version")),
            display = readDisplay(context),
        )
    }

    private fun cleanOrNull(value: String?): String? {
        val trimmed = value?.trim()
        return if (trimmed.isNullOrEmpty() || trimmed == Build.UNKNOWN) null else trimmed
    }

    private fun readDisplay(context: Context): DisplayInfo? = try {
        val metrics = context.resources.displayMetrics
        val manager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val refreshRate = manager.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate ?: 0f
        DisplayInfo(
            widthPx = metrics.widthPixels,
            heightPx = metrics.heightPixels,
            densityDpi = metrics.densityDpi,
            refreshRateHz = refreshRate,
        )
    } catch (e: RuntimeException) {
        null
    }
}
