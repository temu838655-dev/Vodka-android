package com.vodka.android.core.ui

import java.util.Locale

private val VI: Locale = Locale.forLanguageTag("vi-VN")

private const val KIB = 1024.0

fun oneDecimal(value: Double): String = String.format(VI, "%.1f", value)

fun twoDecimals(value: Double): String = String.format(VI, "%.2f", value)

fun formatBytes(bytes: Long): String {
    val value = bytes.toDouble()
    return when {
        value >= KIB * KIB * KIB -> "${oneDecimal(value / (KIB * KIB * KIB))} GiB"
        value >= KIB * KIB -> "${oneDecimal(value / (KIB * KIB))} MiB"
        value >= KIB -> "${oneDecimal(value / KIB)} KiB"
        else -> "$bytes B"
    }
}

fun formatMegabytes(megabytes: Long): String = "$megabytes MB"

fun formatFrequencyKHz(kHz: Long): String {
    val mHz = kHz / 1000.0
    return if (mHz >= 1000.0) "${twoDecimals(mHz / 1000.0)} GHz" else "${mHz.toLong()} MHz"
}

fun formatHex(value: Long, digits: Int = 4): String =
    "0x" + java.lang.Long.toHexString(value).uppercase(Locale.ROOT).padStart(digits, '0')

fun formatLimit(value: Double): String =
    if (value >= 0.0 && value == Math.floor(value) && value < 9.0e15) {
        String.format(VI, "%,d", value.toLong())
    } else {
        twoDecimals(value)
    }

fun formatCelsius(value: Float): String = "${oneDecimal(value.toDouble())} °C"

fun formatPercent(fraction: Float): String = "${(fraction * 100f).toInt()}%"
