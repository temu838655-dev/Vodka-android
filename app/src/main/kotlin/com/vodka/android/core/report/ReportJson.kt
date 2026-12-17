package com.vodka.android.core.report

import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.VulkanReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.serialization.json.Json

object ReportJson {
    private val pretty = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val lenient = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun encode(report: DeviceReport): String = pretty.encodeToString(DeviceReport.serializer(), report)

    fun decode(text: String): DeviceReport = lenient.decodeFromString(DeviceReport.serializer(), text)

    fun parseVulkan(text: String): VulkanReport = lenient.decodeFromString(VulkanReport.serializer(), text)

    fun fileName(epochMs: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(epochMs))
        return "vodka-android-report-$stamp.json"
    }
}
