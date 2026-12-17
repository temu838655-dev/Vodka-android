package com.vodka.android.feature.gpu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.GpuReport
import com.vodka.android.core.model.UiState
import com.vodka.android.core.model.VendorNames
import com.vodka.android.core.model.VulkanDevice
import com.vodka.android.core.model.VulkanProbeStatus
import com.vodka.android.core.model.VulkanVersion
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton
import com.vodka.android.core.ui.color
import com.vodka.android.core.ui.formatBytes
import com.vodka.android.core.ui.formatHex
import com.vodka.android.core.ui.labelRes
import com.vodka.android.core.ui.vulkanDeviceTypeRes

@Composable
fun GpuScreen(
    state: UiState<DeviceReport>,
    onRetry: () -> Unit,
    onProbeAgain: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        title = stringResource(R.string.screen_gpu),
        subtitle = stringResource(R.string.gpu_subtitle),
        onBack = onBack,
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
                item(key = "status") { StatusCard(report.gpu, onProbeAgain) }
                val devices = report.gpu.vulkan.devices
                items(count = devices.size, key = { "device-$it" }) { index ->
                    DeviceCard(devices[index])
                }
                item(key = "system") { SystemCard(report.gpu) }
                item(key = "note") { InfoNote(text = stringResource(R.string.gpu_note)) }
            }
        }
    }
}

@Composable
private fun StatusCard(gpu: GpuReport, onProbeAgain: () -> Unit) {
    SectionCard(
        title = stringResource(R.string.gpu_probe_title),
        trailing = {
            StatusChip(text = stringResource(gpu.probeStatus.labelRes()), color = gpu.probeStatus.color())
        },
    ) {
        when (gpu.probeStatus) {
            VulkanProbeStatus.OK -> {
                KeyValueRow(
                    stringResource(R.string.gpu_device_count),
                    gpu.vulkan.devices.size.toString(),
                )
            }
            VulkanProbeStatus.UNAVAILABLE -> InfoNote(
                text = stringResource(R.string.gpu_unavailable_note),
                tone = VodkaColors.Warn,
            )
            VulkanProbeStatus.ERROR -> InfoNote(
                text = stringResource(R.string.gpu_error_note),
                tone = VodkaColors.Error,
            )
            VulkanProbeStatus.SKIPPED_PREVIOUS_CRASH -> InfoNote(
                text = stringResource(R.string.gpu_skipped_note),
                tone = VodkaColors.Warn,
            )
        }
        val detail = gpu.probeError
        if (!detail.isNullOrBlank() && gpu.probeStatus != VulkanProbeStatus.OK) {
            KeyValueRow(stringResource(R.string.gpu_technical_detail), detail, mono = true)
        }
        if (gpu.probeStatus != VulkanProbeStatus.OK) {
            Spacer(Modifier.size(10.dp))
            VodkaButton(
                text = stringResource(R.string.action_probe_again),
                onClick = onProbeAgain,
            )
        }
    }
}

@Composable
private fun DeviceCard(device: VulkanDevice) {
    val unknown = stringResource(R.string.value_unknown)
    SectionCard(
        title = device.name,
        trailing = {
            if (device.isSoftwareRenderer) {
                StatusChip(text = stringResource(R.string.gpu_software_chip), color = VodkaColors.Warn)
            }
        },
    ) {
        if (device.isSoftwareRenderer) {
            InfoNote(text = stringResource(R.string.gpu_software_note), tone = VodkaColors.Warn)
            Spacer(Modifier.size(8.dp))
        }
        val vendorName = VendorNames.lookup(device.vendorId)
        KeyValueRow(
            stringResource(R.string.gpu_vendor),
            (vendorName?.let { "$it · " } ?: "") + formatHex(device.vendorId),
        )
        KeyValueRow(stringResource(R.string.gpu_device_id), formatHex(device.deviceId), mono = true)
        KeyValueRow(stringResource(R.string.gpu_type), stringResource(vulkanDeviceTypeRes(device.deviceType)))
        KeyValueRow(stringResource(R.string.gpu_api_version), VulkanVersion.format(device.apiVersion))
        KeyValueRow(stringResource(R.string.gpu_driver_name), device.driverName?.ifBlank { null } ?: unknown)
        KeyValueRow(stringResource(R.string.gpu_driver_info), device.driverInfo?.ifBlank { null } ?: unknown)
        KeyValueRow(
            stringResource(R.string.gpu_driver_version_raw),
            formatHex(device.driverVersion, 8),
            mono = true,
        )
        KeyValueRow(stringResource(R.string.gpu_conformance), device.conformanceVersion ?: unknown, mono = true)
        val heap = device.largestDeviceLocalHeapBytes
        KeyValueRow(
            stringResource(R.string.gpu_device_local_heap),
            if (heap != null) formatBytes(heap) else unknown,
        )
    }
}

@Composable
private fun SystemCard(gpu: GpuReport) {
    val unknown = stringResource(R.string.value_unknown)
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    SectionCard(title = stringResource(R.string.gpu_system_title)) {
        val vulkanVersion = gpu.systemVulkanVersion
        KeyValueRow(
            stringResource(R.string.gpu_system_vulkan),
            if (vulkanVersion != null) VulkanVersion.format(vulkanVersion) else stringResource(R.string.gpu_not_declared),
        )
        val level = gpu.systemVulkanLevel
        KeyValueRow(
            stringResource(R.string.gpu_system_level),
            if (level != null) level.toString() else stringResource(R.string.gpu_not_declared),
        )
        KeyValueRow(stringResource(R.string.gpu_system_compute), if (gpu.systemVulkanCompute) yes else no)
        KeyValueRow(stringResource(R.string.gpu_gles), gpu.glEsVersion ?: unknown)
        if (gpu.vulkan.instanceVersion > 0L) {
            KeyValueRow(
                stringResource(R.string.gpu_instance_version),
                VulkanVersion.format(gpu.vulkan.instanceVersion),
            )
        }
    }
}
