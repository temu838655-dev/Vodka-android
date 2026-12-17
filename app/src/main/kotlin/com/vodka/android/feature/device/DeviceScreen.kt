package com.vodka.android.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.CpuReport
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.MemoryReport
import com.vodka.android.core.model.ThermalReport
import com.vodka.android.core.model.UiState
import com.vodka.android.core.report.ReportActions
import com.vodka.android.core.ui.ButtonRow
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton
import com.vodka.android.core.ui.BentoCard
import com.vodka.android.core.ui.formatBytes
import com.vodka.android.core.ui.formatCelsius
import com.vodka.android.core.ui.formatFrequencyKHz
import com.vodka.android.core.ui.formatHex
import com.vodka.android.core.ui.formatMegabytes
import com.vodka.android.core.ui.labelRes
import com.vodka.android.core.ui.oneDecimal
import com.vodka.android.core.ui.twoDecimals
import java.text.DateFormat
import java.util.Date

@Composable
fun DeviceScreen(
    state: UiState<DeviceReport>,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    actions: ReportActions,
) {
    ScreenScaffold(
        title = stringResource(R.string.nav_device),
        subtitle = stringResource(R.string.device_subtitle),
    ) {
        UiStateHost(
            state = state,
            onRetry = onRetry,
            modifier = Modifier.weight(1f),
        ) { report ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "actions") {
                    BentoCard {
                        ButtonRow {
                            VodkaButton(
                                text = stringResource(R.string.action_refresh),
                                onClick = onRefresh,
                                primary = false,
                                modifier = Modifier.weight(1f),
                            )
                            VodkaButton(
                                text = stringResource(R.string.action_save_json),
                                onClick = actions.save,
                                modifier = Modifier.weight(1f),
                            )
                            VodkaButton(
                                text = stringResource(R.string.action_share),
                                onClick = actions.share,
                                primary = false,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                item(key = "device") { DeviceCard(report) }
                item(key = "cpu") { CpuCard(report.cpu) }
                item(key = "memory") { MemoryCard(report.memory) }
                item(key = "thermal") { ThermalCard(report.thermal) }
                item(key = "meta") { MetaCard(report) }
            }
        }
    }
}

@Composable
private fun DeviceCard(report: DeviceReport) {
    val device = report.device
    val unknown = stringResource(R.string.value_unknown)
    SectionCard(title = stringResource(R.string.device_section_device)) {
        KeyValueRow(stringResource(R.string.device_manufacturer), device.manufacturer.ifBlank { unknown })
        KeyValueRow(stringResource(R.string.device_model), device.model.ifBlank { unknown })
        KeyValueRow(stringResource(R.string.device_codename), device.device.ifBlank { unknown }, mono = true)
        KeyValueRow(stringResource(R.string.device_hardware), device.hardware.ifBlank { unknown }, mono = true)
        KeyValueRow(stringResource(R.string.device_board), device.board.ifBlank { unknown }, mono = true)
        val soc = listOfNotNull(device.socManufacturer, device.socModel).joinToString(" ")
        KeyValueRow(stringResource(R.string.device_soc), soc.ifBlank { unknown })
        KeyValueRow(
            stringResource(R.string.device_android),
            "${device.androidRelease} (API ${device.sdkInt})",
        )
        KeyValueRow(stringResource(R.string.device_security_patch), device.securityPatch ?: unknown)
        KeyValueRow(stringResource(R.string.device_kernel), device.kernel ?: unknown, mono = true)
        val display = device.display
        if (display != null) {
            KeyValueRow(
                stringResource(R.string.device_display),
                "${display.widthPx}×${display.heightPx} · ${display.densityDpi} dpi · " +
                    oneDecimal(display.refreshRateHz.toDouble()) + " Hz",
            )
        }
    }
}

private data class FeatureSpec(val label: Int, val flags: List<String>)

private val cpuFeatureSpecs = listOf(
    FeatureSpec(R.string.cpu_feature_neon, listOf("asimd")),
    FeatureSpec(R.string.cpu_feature_aes, listOf("aes")),
    FeatureSpec(R.string.cpu_feature_sha, listOf("sha1", "sha2")),
    FeatureSpec(R.string.cpu_feature_crc32, listOf("crc32")),
    FeatureSpec(R.string.cpu_feature_atomics, listOf("atomics")),
    FeatureSpec(R.string.cpu_feature_dotprod, listOf("asimddp")),
    FeatureSpec(R.string.cpu_feature_fp16, listOf("fphp", "asimdhp")),
    FeatureSpec(R.string.cpu_feature_sve, listOf("sve")),
    FeatureSpec(R.string.cpu_feature_sve2, listOf("sve2")),
)

@Composable
private fun CpuCard(cpu: CpuReport) {
    val unknown = stringResource(R.string.value_unknown)
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    SectionCard(title = stringResource(R.string.device_section_cpu)) {
        KeyValueRow(stringResource(R.string.cpu_primary_abi), cpu.primaryAbi.ifBlank { unknown }, mono = true)
        KeyValueRow(stringResource(R.string.cpu_supported_abis), cpu.supportedAbis.joinToString(", "), mono = true)
        KeyValueRow(stringResource(R.string.cpu_process_64bit), if (cpu.appProcessIs64Bit) yes else no)
        KeyValueRow(stringResource(R.string.cpu_logical_cores), cpu.logicalCores.toString())
        val pageSize = cpu.pageSizeBytes
        KeyValueRow(
            stringResource(R.string.cpu_page_size),
            if (pageSize != null) formatBytes(pageSize) else unknown,
        )
        cpu.cores.forEach { core ->
            val arch = core.microarchitecture
                ?: if (core.part != null) formatHex(core.part.toLong(), 3) else unknown
            val freq = core.maxFreqKHz?.let { formatFrequencyKHz(it) } ?: unknown
            KeyValueRow(
                label = stringResource(R.string.cpu_core_label) + " " + core.index,
                value = "$arch · $freq",
            )
        }
        if (cpu.cores.none { it.maxFreqKHz != null }) {
            KeyValueRow(stringResource(R.string.cpu_max_freq), stringResource(R.string.cpu_freq_hidden))
        }
        cpuFeatureSpecs.forEach { spec ->
            val supported = spec.flags.all { cpu.hasFeature(it) }
            KeyValueRow(stringResource(spec.label), if (supported) yes else no)
        }
        if (cpu.features.isEmpty()) {
            KeyValueRow(stringResource(R.string.cpu_features_title), stringResource(R.string.cpu_features_hidden))
        }
    }
}

@Composable
private fun MemoryCard(memory: MemoryReport) {
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    val unknown = stringResource(R.string.value_unknown)
    SectionCard(title = stringResource(R.string.device_section_memory)) {
        KeyValueRow(stringResource(R.string.mem_total), formatBytes(memory.totalBytes))
        KeyValueRow(stringResource(R.string.mem_available), formatBytes(memory.availableBytes))
        KeyValueRow(stringResource(R.string.mem_low_threshold), formatBytes(memory.lowMemoryThresholdBytes))
        KeyValueRow(stringResource(R.string.mem_is_low), if (memory.isLowMemory) yes else no)
        KeyValueRow(stringResource(R.string.mem_class), formatMegabytes(memory.memoryClassMb.toLong()))
        KeyValueRow(stringResource(R.string.mem_large_class), formatMegabytes(memory.largeMemoryClassMb.toLong()))
        KeyValueRow(stringResource(R.string.mem_low_ram_device), if (memory.isLowRamDevice) yes else no)
        KeyValueRow(stringResource(R.string.mem_max_heap), formatBytes(memory.maxHeapBytes))
        val swapTotal = memory.swapTotalBytes
        val swapFree = memory.swapFreeBytes
        KeyValueRow(
            stringResource(R.string.mem_swap),
            if (swapTotal != null && swapFree != null) {
                formatBytes(swapFree) + " / " + formatBytes(swapTotal)
            } else {
                unknown
            },
        )
    }
}

@Composable
private fun ThermalCard(thermal: ThermalReport) {
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    val unknown = stringResource(R.string.value_unknown)
    SectionCard(title = stringResource(R.string.device_section_thermal)) {
        val status = thermal.thermalStatus
        KeyValueRow(
            stringResource(R.string.thermal_status_label),
            if (status != null) stringResource(status.labelRes()) else stringResource(R.string.thermal_unsupported),
        )
        val headroom = thermal.thermalHeadroom
        KeyValueRow(
            stringResource(R.string.thermal_headroom),
            if (headroom != null) twoDecimals(headroom.toDouble()) else unknown,
        )
        val temp = thermal.batteryTempCelsius
        KeyValueRow(stringResource(R.string.thermal_battery_temp), if (temp != null) formatCelsius(temp) else unknown)
        val level = thermal.batteryLevelPercent
        KeyValueRow(stringResource(R.string.thermal_battery_level), if (level != null) "$level%" else unknown)
        val charging = thermal.isCharging
        KeyValueRow(
            stringResource(R.string.thermal_charging),
            when (charging) {
                null -> unknown
                true -> yes
                false -> no
            },
        )
        KeyValueRow(stringResource(R.string.thermal_power_save), if (thermal.isPowerSaveMode) yes else no)
    }
}

@Composable
private fun MetaCard(report: DeviceReport) {
    SectionCard(title = stringResource(R.string.device_section_report)) {
        KeyValueRow(
            stringResource(R.string.report_generated_at),
            DateFormat.getDateTimeInstance().format(Date(report.generatedAtEpochMs)),
        )
        KeyValueRow(stringResource(R.string.report_schema), report.schemaVersion.toString())
        KeyValueRow(stringResource(R.string.report_app_version), report.appVersion)
    }
}
