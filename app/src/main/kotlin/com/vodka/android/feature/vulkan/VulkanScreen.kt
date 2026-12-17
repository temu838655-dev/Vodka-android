package com.vodka.android.feature.vulkan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.UiState
import com.vodka.android.core.model.VulkanDevice
import com.vodka.android.core.model.VulkanProbeStatus
import com.vodka.android.core.theme.MonoStyle
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.BentoCard
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton
import com.vodka.android.core.ui.formatBytes
import com.vodka.android.core.ui.formatLimit

private const val TAB_EXTENSIONS = 0
private const val TAB_FEATURES = 1
private const val TAB_LIMITS = 2
private const val TAB_MEMORY = 3

@Composable
fun VulkanScreen(
    state: UiState<DeviceReport>,
    onRetry: () -> Unit,
    onProbeAgain: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        title = stringResource(R.string.screen_vulkan),
        subtitle = stringResource(R.string.vulkan_subtitle),
        onBack = onBack,
    ) {
        UiStateHost(
            state = state,
            onRetry = onRetry,
            modifier = Modifier.weight(1f),
        ) { report ->
            val device = report.gpu.vulkan.primaryDevice
            if (device == null || report.gpu.probeStatus != VulkanProbeStatus.OK) {
                NoDeviceContent(report = report, onProbeAgain = onProbeAgain)
            } else {
                InspectorContent(report = report, device = device)
            }
        }
    }
}

@Composable
private fun NoDeviceContent(report: DeviceReport, onProbeAgain: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InfoNote(text = stringResource(R.string.vulkan_no_device), tone = VodkaColors.Warn)
        val detail = report.gpu.probeError
        if (!detail.isNullOrBlank()) {
            KeyValueRow(stringResource(R.string.gpu_technical_detail), detail, mono = true)
        }
        VodkaButton(text = stringResource(R.string.action_probe_again), onClick = onProbeAgain)
    }
}

@Composable
private fun InspectorContent(report: DeviceReport, device: VulkanDevice) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_EXTENSIONS) }
    val labels = listOf(
        stringResource(R.string.vulkan_tab_extensions),
        stringResource(R.string.vulkan_tab_features),
        stringResource(R.string.vulkan_tab_limits),
        stringResource(R.string.vulkan_tab_memory),
    )
    Column(modifier = Modifier.fillMaxSize()) {
        TabPills(
            labels = labels,
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        when (tab) {
            TAB_EXTENSIONS -> ExtensionsTab(report.gpu.vulkan.instanceExtensions, device.extensions)
            TAB_FEATURES -> FeaturesTab(device)
            TAB_LIMITS -> LimitsTab(device)
            else -> MemoryTab(device)
        }
    }
}

@Composable
private fun TabPills(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) VodkaColors.AccentDim else VodkaColors.Surface)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) VodkaColors.Accent else VodkaColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun ExtensionsTab(instanceExtensions: List<String>, deviceExtensions: List<String>) {
    var query by rememberSaveable { mutableStateOf("") }
    val needle = query.trim()
    val filteredInstance = instanceExtensions.filter { it.contains(needle, ignoreCase = true) }
    val filteredDevice = deviceExtensions.filter { it.contains(needle, ignoreCase = true) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                singleLine = true,
                label = { Text(stringResource(R.string.vulkan_search_hint)) },
            )
        }
        item(key = "device-header") {
            ListHeader(
                title = stringResource(R.string.vulkan_device_extensions),
                count = filteredDevice.size,
                total = deviceExtensions.size,
            )
        }
        items(items = filteredDevice, key = { "d-$it" }) { name -> MonoLine(name) }
        item(key = "instance-header") {
            ListHeader(
                title = stringResource(R.string.vulkan_instance_extensions),
                count = filteredInstance.size,
                total = instanceExtensions.size,
                topPadding = 16.dp,
            )
        }
        items(items = filteredInstance, key = { "i-$it" }) { name -> MonoLine(name) }
    }
}

@Composable
private fun ListHeader(title: String, count: Int, total: Int, topPadding: Dp = 6.dp) {
    Text(
        text = "$title ($count/$total)",
        style = MaterialTheme.typography.titleMedium,
        color = VodkaColors.TextPrimary,
        modifier = Modifier.padding(top = topPadding, bottom = 6.dp),
    )
}

@Composable
private fun MonoLine(text: String) {
    Text(
        text = text,
        style = MonoStyle,
        color = VodkaColors.TextPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    )
}

@Composable
private fun FeaturesTab(device: VulkanDevice) {
    val groups = device.features.entries.groupBy({ it.key.substringBefore('.') }, { it })
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (groups.isEmpty()) {
            item(key = "empty") { InfoNote(text = stringResource(R.string.vulkan_no_features)) }
        }
        groups.forEach { (group, entries) ->
            item(key = "group-$group") {
                SectionCard(title = groupTitle(group)) {
                    entries.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = entry.key.substringAfter('.'),
                                modifier = Modifier.weight(1f),
                                style = MonoStyle,
                                color = VodkaColors.TextPrimary,
                            )
                            Text(
                                text = if (entry.value) yes else no,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (entry.value) VodkaColors.Ok else VodkaColors.Neutral,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun groupTitle(group: String): String = when (group) {
    "core" -> stringResource(R.string.vulkan_group_core)
    "v11" -> stringResource(R.string.vulkan_group_v11)
    "v12" -> stringResource(R.string.vulkan_group_v12)
    "v13" -> stringResource(R.string.vulkan_group_v13)
    else -> group
}

@Composable
private fun LimitsTab(device: VulkanDevice) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "limits") {
            SectionCard(title = stringResource(R.string.vulkan_tab_limits)) {
                if (device.limits.isEmpty()) {
                    Text(
                        text = stringResource(R.string.vulkan_no_limits),
                        style = MaterialTheme.typography.bodyMedium,
                        color = VodkaColors.TextSecondary,
                    )
                }
                device.limits.forEach { (name, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = name,
                            modifier = Modifier.weight(0.62f),
                            style = MonoStyle,
                            color = VodkaColors.TextSecondary,
                        )
                        Text(
                            text = formatLimit(value),
                            modifier = Modifier.weight(0.38f),
                            style = MonoStyle,
                            color = VodkaColors.TextPrimary,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryTab(device: VulkanDevice) {
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "heaps") {
            SectionCard(title = stringResource(R.string.vulkan_heaps_title)) {
                device.memoryHeaps.forEachIndexed { index, heap ->
                    KeyValueRow(
                        label = stringResource(R.string.vulkan_heap_label) + " " + index,
                        value = formatBytes(heap.sizeBytes) + " · " +
                            stringResource(R.string.vulkan_device_local) + ": " +
                            if (heap.deviceLocal) yes else no,
                    )
                }
                KeyValueRow(
                    stringResource(R.string.vulkan_memory_types),
                    device.memoryTypeCount.toString(),
                )
            }
        }
        item(key = "queues") {
            SectionCard(title = stringResource(R.string.vulkan_queues_title)) {
                if (device.queueFamilies.isEmpty()) {
                    Text(
                        text = stringResource(R.string.vulkan_no_queues),
                        style = MaterialTheme.typography.bodyMedium,
                        color = VodkaColors.TextSecondary,
                    )
                }
                device.queueFamilies.forEachIndexed { index, family ->
                    val caps = buildList {
                        if (family.graphics) add(stringResource(R.string.vulkan_queue_graphics))
                        if (family.compute) add(stringResource(R.string.vulkan_queue_compute))
                        if (family.transfer) add(stringResource(R.string.vulkan_queue_transfer))
                        if (family.sparseBinding) add(stringResource(R.string.vulkan_queue_sparse))
                    }
                    KeyValueRow(
                        label = stringResource(R.string.vulkan_queue_family) + " " + index,
                        value = family.queueCount.toString() + " · " + caps.joinToString(", "),
                    )
                }
            }
        }
    }
}
