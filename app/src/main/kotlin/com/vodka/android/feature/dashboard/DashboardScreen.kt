package com.vodka.android.feature.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.UiState
import com.vodka.android.core.model.VulkanVersion
import com.vodka.android.core.nav.Route
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.BentoCard
import com.vodka.android.core.ui.RingGauge
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.color
import com.vodka.android.core.ui.formatBytes
import com.vodka.android.core.ui.formatCelsius
import com.vodka.android.core.ui.formatPercent
import com.vodka.android.core.ui.labelRes

@Composable
fun DashboardScreen(
    state: UiState<DeviceReport>,
    onRetry: () -> Unit,
    onOpen: (Route) -> Unit,
) {
    ScreenScaffold(
        title = stringResource(R.string.app_name),
        subtitle = stringResource(R.string.dashboard_subtitle),
    ) {
        UiStateHost(
            state = state,
            onRetry = onRetry,
            modifier = Modifier.weight(1f),
        ) { report ->
            DashboardContent(report = report, onOpen = onOpen)
        }
    }
}

@Composable
private fun DashboardContent(report: DeviceReport, onOpen: (Route) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "hero") { HeroCard(report) }
        item(key = "stats") { StatsRow(report) }
        item(key = "thermal") { ThermalCard(report) }
        item(key = "tools") { ToolsGrid(onOpen) }
        item(key = "roadmap") { RoadmapCard() }
    }
}

@Composable
private fun HeroCard(report: DeviceReport) {
    val classification = report.classification
    val total = classification.factors.size
    val measured = classification.measuredFactorCount
    val tierColor = classification.tier.color()
    BentoCard(
        corner = 28.dp,
        contentPadding = PaddingValues(20.dp),
        borderColor = tierColor.copy(alpha = 0.35f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            RingGauge(
                fraction = if (total > 0) measured / total.toFloat() else 0f,
                modifier = Modifier.size(112.dp),
                color = tierColor,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$measured/$total",
                        style = MaterialTheme.typography.headlineMedium,
                        color = VodkaColors.TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_measured_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = VodkaColors.TextSecondary,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.dashboard_tier_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VodkaColors.TextSecondary,
                )
                Text(
                    text = stringResource(classification.tier.labelRes()),
                    style = MaterialTheme.typography.titleLarge,
                    color = tierColor,
                )
                StatusChip(
                    text = stringResource(classification.verification.labelRes()),
                    color = classification.verification.color(),
                )
            }
        }
        Spacer(Modifier.size(14.dp))
        Text(
            text = stringResource(R.string.dashboard_hero_note),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
    }
}

@Composable
private fun StatsRow(report: DeviceReport) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val memory = report.memory
        BentoCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            corner = 18.dp,
        ) {
            Text(
                text = stringResource(R.string.dashboard_ram_title),
                style = MaterialTheme.typography.bodyMedium,
                color = VodkaColors.TextSecondary,
            )
            Text(
                text = formatBytes(memory.totalBytes),
                style = MaterialTheme.typography.titleLarge,
                color = VodkaColors.TextPrimary,
            )
            Spacer(Modifier.size(10.dp))
            LinearProgressIndicator(
                progress = { memory.usedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = VodkaColors.Accent,
                trackColor = VodkaColors.Outline,
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.dashboard_ram_used) + " " +
                    formatBytes(memory.usedBytes) + " (" + formatPercent(memory.usedFraction) + ")",
                style = MaterialTheme.typography.bodySmall,
                color = VodkaColors.TextSecondary,
            )
        }

        val device = report.gpu.vulkan.primaryDevice
        BentoCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            corner = 18.dp,
        ) {
            Text(
                text = stringResource(R.string.dashboard_vulkan_title),
                style = MaterialTheme.typography.bodyMedium,
                color = VodkaColors.TextSecondary,
            )
            Text(
                text = if (device != null) {
                    VulkanVersion.format(device.apiVersion)
                } else {
                    stringResource(report.gpu.probeStatus.labelRes())
                },
                style = MaterialTheme.typography.titleLarge,
                color = VodkaColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.size(10.dp))
            Text(
                text = device?.name ?: stringResource(R.string.dashboard_no_device),
                style = MaterialTheme.typography.bodySmall,
                color = VodkaColors.TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThermalCard(report: DeviceReport) {
    val thermal = report.thermal
    val status = thermal.thermalStatus
    SectionCard(
        title = stringResource(R.string.dashboard_thermal_title),
        trailing = {
            if (status != null) {
                StatusChip(text = stringResource(status.labelRes()), color = status.color())
            } else {
                StatusChip(text = stringResource(R.string.thermal_unsupported), color = VodkaColors.Neutral)
            }
        },
    ) {
        val battery = thermal.batteryTempCelsius
        val level = thermal.batteryLevelPercent
        Text(
            text = buildString {
                append(stringResource(R.string.dashboard_battery_label))
                append(' ')
                append(if (battery != null) formatCelsius(battery) else stringResource(R.string.value_unknown))
                if (level != null) {
                    append(" · ")
                    append(level)
                    append('%')
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextPrimary,
        )
        if (report.classification.thermalWarning) {
            Spacer(Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.dashboard_thermal_warning),
                style = MaterialTheme.typography.bodySmall,
                color = VodkaColors.Warn,
            )
        }
    }
}

private data class Tool(
    val route: Route,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val implemented: Boolean,
)

private val tools = listOf(
    Tool(Route.Device, R.string.nav_device, R.string.tool_device_desc, true),
    Tool(Route.Gpu, R.string.screen_gpu, R.string.tool_gpu_desc, true),
    Tool(Route.Vulkan, R.string.screen_vulkan, R.string.tool_vulkan_desc, true),
    Tool(Route.Compat, R.string.nav_compat, R.string.tool_compat_desc, true),
    Tool(Route.Feasibility, R.string.screen_feasibility, R.string.tool_feasibility_desc, true),
    Tool(Route.CpuTranslator, R.string.screen_cpu, R.string.tool_cpu_desc, false),
    Tool(Route.Runtime, R.string.screen_runtime, R.string.tool_runtime_desc, false),
    Tool(Route.Library, R.string.nav_library, R.string.tool_library_desc, true),
    Tool(Route.Perf, R.string.screen_perf, R.string.tool_perf_desc, true),
    Tool(Route.Logs, R.string.screen_logs, R.string.tool_logs_desc, true),
    Tool(Route.Settings, R.string.nav_settings, R.string.tool_settings_desc, true),
)

@Composable
private fun ToolsGrid(onOpen: (Route) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.dashboard_tools_title),
            style = MaterialTheme.typography.titleMedium,
            color = VodkaColors.TextPrimary,
        )
        tools.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { tool ->
                    ToolTile(
                        tool = tool,
                        onClick = { onOpen(tool.route) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolTile(tool: Tool, onClick: () -> Unit, modifier: Modifier = Modifier) {
    BentoCard(
        modifier = modifier,
        onClick = onClick,
        corner = 16.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = stringResource(tool.title),
            style = MaterialTheme.typography.titleMedium,
            color = VodkaColors.TextPrimary,
        )
        Spacer(Modifier.size(4.dp))
        Text(
            text = stringResource(tool.description),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
        Spacer(Modifier.size(10.dp))
        if (tool.implemented) {
            StatusChip(text = stringResource(R.string.tool_status_active), color = VodkaColors.Ok)
        } else {
            StatusChip(text = stringResource(R.string.tool_status_not_implemented), color = VodkaColors.Neutral)
        }
    }
}

private enum class PhaseStatus { PARTIAL, IN_PROGRESS, NOT_STARTED }

private data class Phase(@StringRes val name: Int, val status: PhaseStatus)

private val phases = listOf(
    Phase(R.string.roadmap_p1, PhaseStatus.PARTIAL),
    Phase(R.string.roadmap_p2, PhaseStatus.IN_PROGRESS),
    Phase(R.string.roadmap_p3, PhaseStatus.IN_PROGRESS),
    Phase(R.string.roadmap_p4, PhaseStatus.NOT_STARTED),
    Phase(R.string.roadmap_p5, PhaseStatus.NOT_STARTED),
    Phase(R.string.roadmap_p6, PhaseStatus.NOT_STARTED),
    Phase(R.string.roadmap_p7, PhaseStatus.NOT_STARTED),
    Phase(R.string.roadmap_p8, PhaseStatus.NOT_STARTED),
    Phase(R.string.roadmap_p9, PhaseStatus.NOT_STARTED),
    Phase(R.string.roadmap_p10, PhaseStatus.NOT_STARTED),
)

@Composable
private fun RoadmapCard() {
    SectionCard(title = stringResource(R.string.roadmap_title)) {
        phases.forEachIndexed { index, phase ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${index + 1}. " + stringResource(phase.name),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VodkaColors.TextPrimary,
                )
                when (phase.status) {
                    PhaseStatus.PARTIAL -> StatusChip(
                        text = stringResource(R.string.roadmap_status_partial),
                        color = VodkaColors.Warn,
                    )
                    PhaseStatus.IN_PROGRESS -> StatusChip(
                        text = stringResource(R.string.roadmap_status_in_progress),
                        color = VodkaColors.Accent,
                    )
                    PhaseStatus.NOT_STARTED -> StatusChip(
                        text = stringResource(R.string.roadmap_status_not_started),
                        color = VodkaColors.Neutral,
                    )
                }
            }
        }
        Spacer(Modifier.size(6.dp))
        Text(
            text = stringResource(R.string.roadmap_note),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
    }
}
