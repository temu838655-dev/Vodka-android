package com.vodka.android.core.hwprobe

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.vodka.android.core.model.ThermalReport
import com.vodka.android.core.model.ThermalStatus

object ThermalProbe {

    fun read(context: Context): ThermalReport {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

        val status: ThermalStatus? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ThermalStatus.fromAndroid(power.currentThermalStatus)
        } else {
            null
        }

        val headroom: Float? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            power.getThermalHeadroom(HEADROOM_FORECAST_SECONDS).takeUnless { it.isNaN() }
        } else {
            null
        }

        val rawTemp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val chargeStatus = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

        return ThermalReport(
            thermalStatus = status,
            thermalHeadroom = headroom,
            batteryTempCelsius = if (rawTemp == Int.MIN_VALUE) null else rawTemp / 10f,
            batteryLevelPercent = if (level >= 0 && scale > 0) level * 100 / scale else null,
            isCharging = if (chargeStatus < 0) {
                null
            } else {
                chargeStatus == BatteryManager.BATTERY_STATUS_CHARGING ||
                    chargeStatus == BatteryManager.BATTERY_STATUS_FULL
            },
            isPowerSaveMode = power.isPowerSaveMode,
        )
    }

    private const val HEADROOM_FORECAST_SECONDS = 10
}
