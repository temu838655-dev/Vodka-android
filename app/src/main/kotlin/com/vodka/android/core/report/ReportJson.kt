package com.vodka.android.core.report

import com.vodka.android.core.feasibility.FeasibilityProbe
import com.vodka.android.core.feasibility.FeasibilityReport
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

    fun encodeFeasibility(report: FeasibilityReport): String =
        pretty.encodeToString(FeasibilityReport.serializer(), report)

    fun decodeFeasibility(text: String): FeasibilityReport =
        lenient.decodeFromString(FeasibilityReport.serializer(), text)

    fun parseFeasibility(text: String): FeasibilityProbe =
        lenient.decodeFromString(FeasibilityProbe.serializer(), text)

    fun fileName(epochMs: Long): String = "vodka-android-report-${stamp(epochMs)}.json"

    fun feasibilityFileName(epochMs: Long): String = "vodka-android-feasibility-${stamp(epochMs)}.json"

    private fun stamp(epochMs: Long): String =
        SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(epochMs))
}
