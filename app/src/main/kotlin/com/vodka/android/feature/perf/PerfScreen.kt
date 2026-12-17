package com.vodka.android.feature.perf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vodka.android.R
import com.vodka.android.core.model.UiState
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.BentoCard
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.LineChart
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton
import com.vodka.android.core.ui.color
import com.vodka.android.core.ui.formatCelsius
import com.vodka.android.core.ui.labelRes
import com.vodka.android.core.ui.oneDecimal
import com.vodka.android.core.ui.twoDecimals

@Composable
fun PerfScreen(
    onBack: () -> Unit,
    viewModel: PerfViewModel = viewModel(),
) {
    val samples by viewModel.samples.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val state: UiState<List<PerfSample>> =
        if (samples.isEmpty()) UiState.Loading else UiState.Success(samples)

    ScreenScaffold(
        title = stringResource(R.string.screen_perf),
        subtitle = stringResource(R.string.perf_subtitle),
        onBack = onBack,
    ) {
        VodkaButton(
            text = stringResource(if (running) R.string.perf_pause else R.string.perf_resume),
            onClick = viewModel::toggleRunning,
            primary = !running,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        UiStateHost(
            state = state,
            onRetry = viewModel::toggleRunning,
            modifier = Modifier.weight(1f),
        ) { history ->
            PerfContent(history)
        }
    }
}

@Composable
private fun PerfContent(history: List<PerfSample>) {
    val latest = history.last()
    val unavailable = stringResource(R.string.perf_unavailable)

    val ramValues = history.map { it.availableRamMb }
    val tempValues = history.mapNotNull { it.batteryTempCelsius }
    val headroomValues = history.mapNotNull { it.thermalHeadroom }
    val freqValues = history.mapNotNull { it.cpuFreqMhz }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ram") {
            MetricCard(
                title = stringResource(R.string.perf_ram_title),
                valueText = oneDecimal(latest.availableRamMb.toDouble()) + " MB",
                values = ramValues,
                emptyText = unavailable,
            )
        }
        item(key = "battery") {
            MetricCard(
                title = stringResource(R.string.perf_battery_title),
                valueText = latest.batteryTempCelsius?.let { formatCelsius(it) },
                values = tempValues,
                emptyText = unavailable,
                lineColor = VodkaColors.Warn,
            )
        }
        item(key = "headroom") {
            MetricCard(
                title = stringResource(R.string.perf_headroom_title),
                valueText = latest.thermalHeadroom?.let { twoDecimals(it.toDouble()) },
                values = headroomValues,
                emptyText = unavailable,
                lineColor = VodkaColors.Violet,
                trailing = {
                    val status = latest.thermalStatus
                    if (status != null) {
                        StatusChip(text = stringResource(status.labelRes()), color = status.color())
                    }
                },
            )
        }
        item(key = "cpu") {
            MetricCard(
                title = stringResource(R.string.perf_cpu_title),
                valueText = latest.cpuFreqMhz?.let { oneDecimal(it.toDouble()) + " MHz" },
                values = freqValues,
                emptyText = stringResource(R.string.perf_cpu_hidden),
                lineColor = VodkaColors.Ok,
            )
        }
        item(key = "note") { InfoNote(text = stringResource(R.string.perf_note)) }
    }
}

@Composable
private fun MetricCard(
    title: String,
    valueText: String?,
    values: List<Float>,
    emptyText: String,
    modifier: Modifier = Modifier,
    lineColor: Color = VodkaColors.Accent,
    trailing: (@Composable () -> Unit)? = null,
) {
    BentoCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = VodkaColors.TextSecondary,
            )
            if (trailing != null) trailing()
        }
        Text(
            text = valueText ?: emptyText,
            style = MaterialTheme.typography.titleLarge,
            color = if (valueText != null) VodkaColors.TextPrimary else VodkaColors.TextSecondary,
        )
        Spacer(Modifier.size(8.dp))
        if (values.size >= 2) {
            LineChart(
                values = values,
                description = title + " " + (valueText ?: emptyText),
                lineColor = lineColor,
            )
        }
    }
}
