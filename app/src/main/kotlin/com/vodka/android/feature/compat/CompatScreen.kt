package com.vodka.android.feature.compat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.Classification
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.Factor
import com.vodka.android.core.model.FactorAssessment
import com.vodka.android.core.model.FactorLevel
import com.vodka.android.core.model.RequirementCheck
import com.vodka.android.core.model.Thresholds
import com.vodka.android.core.model.UiState
import com.vodka.android.core.model.VerificationState
import com.vodka.android.core.model.VulkanVersion
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.BentoCard
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.color
import com.vodka.android.core.ui.descriptionRes
import com.vodka.android.core.ui.formatBytes
import com.vodka.android.core.ui.formatFrequencyKHz
import com.vodka.android.core.ui.labelRes

@Composable
fun CompatScreen(
    state: UiState<DeviceReport>,
    onRetry: () -> Unit,
) {
    ScreenScaffold(
        title = stringResource(R.string.nav_compat),
        subtitle = stringResource(R.string.compat_subtitle),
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
                item(key = "summary") { SummaryCard(report.classification) }
                if (report.classification.thermalWarning) {
                    item(key = "thermal-warning") {
                        InfoNote(text = stringResource(R.string.compat_thermal_warning), tone = VodkaColors.Warn)
                    }
                }
                item(key = "ladder") { LadderCard(report.classification.verification) }
                item(key = "requirements") { RequirementsCard(report.classification.requirements) }
                item(key = "factors") { FactorsCard(report) }
                item(key = "thresholds") { ThresholdsCard() }
                item(key = "games") { GamesCard() }
            }
        }
    }
}

@Composable
private fun SummaryCard(classification: Classification) {
    BentoCard(
        corner = 28.dp,
        contentPadding = PaddingValues(20.dp),
        borderColor = classification.tier.color().copy(alpha = 0.35f),
    ) {
        Text(
            text = stringResource(R.string.compat_tier_title),
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextSecondary,
        )
        Text(
            text = stringResource(classification.tier.labelRes()),
            style = MaterialTheme.typography.headlineMedium,
            color = classification.tier.color(),
        )
        Spacer(Modifier.size(10.dp))
        StatusChip(
            text = stringResource(classification.verification.labelRes()),
            color = classification.verification.color(),
        )
        Spacer(Modifier.size(10.dp))
        Text(
            text = stringResource(classification.verification.descriptionRes()),
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextPrimary,
        )
        Spacer(Modifier.size(10.dp))
        Text(
            text = stringResource(R.string.compat_no_fps_note),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
    }
}

@Composable
private fun LadderCard(current: VerificationState) {
    SectionCard(title = stringResource(R.string.compat_ladder_title)) {
        VerificationState.entries.forEach { step ->
            val isCurrent = step == current
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(step.labelRes()),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCurrent) step.color() else VodkaColors.TextPrimary,
                    )
                    when {
                        isCurrent -> StatusChip(
                            text = stringResource(R.string.compat_ladder_current),
                            color = step.color(),
                        )
                        step == VerificationState.EXPERIMENTAL_RUNTIME_CAPABLE -> StatusChip(
                            text = stringResource(R.string.compat_ladder_no_runtime),
                            color = VodkaColors.Neutral,
                        )
                        step == VerificationState.PASSED_GAME_TESTS -> StatusChip(
                            text = stringResource(R.string.compat_ladder_no_tests),
                            color = VodkaColors.Neutral,
                        )
                        else -> Unit
                    }
                }
                Text(
                    text = stringResource(step.descriptionRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = VodkaColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun RequirementsCard(requirements: List<RequirementCheck>) {
    SectionCard(title = stringResource(R.string.compat_requirements_title)) {
        requirements.forEach { check ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(check.id.labelRes()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VodkaColors.TextPrimary,
                )
                when (check.passed) {
                    true -> StatusChip(text = stringResource(R.string.req_passed), color = VodkaColors.Ok)
                    false -> StatusChip(text = stringResource(R.string.req_failed), color = VodkaColors.Error)
                    null -> StatusChip(text = stringResource(R.string.req_unknown), color = VodkaColors.Neutral)
                }
            }
        }
    }
}

@Composable
private fun FactorsCard(report: DeviceReport) {
    SectionCard(title = stringResource(R.string.compat_factors_title)) {
        report.classification.factors.forEach { assessment ->
            FactorRow(assessment = assessment, detail = factorDetail(assessment.factor, report))
        }
    }
}

@Composable
private fun FactorRow(assessment: FactorAssessment, detail: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(assessment.factor.labelRes()),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = VodkaColors.TextPrimary,
            )
            StatusChip(
                text = stringResource(assessment.level.labelRes()),
                color = assessment.level.color(),
            )
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
    }
}

@Composable
private fun factorDetail(factor: Factor, report: DeviceReport): String {
    val unknown = stringResource(R.string.value_unknown)
    val device = report.gpu.vulkan.primaryDevice
    return when (factor) {
        Factor.CPU -> {
            val freq = report.cpu.maxFreqKHz
            report.cpu.logicalCores.toString() + " " + stringResource(R.string.compat_unit_cores) +
                if (freq != null) " · " + formatFrequencyKHz(freq) else ""
        }
        Factor.GPU -> device?.name ?: stringResource(R.string.dashboard_no_device)
        Factor.RAM -> formatBytes(report.memory.totalBytes)
        Factor.VULKAN -> if (device != null) VulkanVersion.format(device.apiVersion) else unknown
        Factor.DRIVER_STABILITY -> stringResource(R.string.compat_detail_needs_tests)
        Factor.MEMORY_BUDGET -> {
            val heap = device?.largestDeviceLocalHeapBytes
            when {
                heap == null -> unknown
                heap * 4L >= report.memory.totalBytes * 3L ->
                    formatBytes(heap) + " · " + stringResource(R.string.compat_detail_shared_memory)
                else -> formatBytes(heap)
            }
        }
        Factor.THERMAL -> {
            val status = report.thermal.thermalStatus
            (if (status != null) stringResource(status.labelRes()) else stringResource(R.string.thermal_unsupported)) +
                " · " + stringResource(R.string.compat_detail_snapshot_only)
        }
        Factor.SUSTAINED_PERFORMANCE -> stringResource(R.string.compat_detail_needs_long_run)
    }
}

@Composable
private fun ThresholdsCard() {
    SectionCard(title = stringResource(R.string.compat_thresholds_title)) {
        KeyValueRow(
            stringResource(R.string.compat_threshold_ram_mid),
            "≥ " + formatBytes(Thresholds.RAM_MID_BYTES),
        )
        KeyValueRow(
            stringResource(R.string.compat_threshold_ram_high),
            "≥ " + formatBytes(Thresholds.RAM_HIGH_BYTES),
        )
        KeyValueRow(
            stringResource(R.string.compat_threshold_heap_mid),
            "≥ " + formatBytes(Thresholds.HEAP_MID_BYTES),
        )
        KeyValueRow(
            stringResource(R.string.compat_threshold_heap_high),
            "≥ " + formatBytes(Thresholds.HEAP_HIGH_BYTES),
        )
        KeyValueRow(
            stringResource(R.string.compat_threshold_cpu_min),
            "≥ " + Thresholds.CPU_MIN_CORES + " " + stringResource(R.string.compat_unit_cores),
        )
        KeyValueRow(
            stringResource(R.string.compat_threshold_cpu_high),
            "≥ " + Thresholds.CPU_HIGH_CORES + " " + stringResource(R.string.compat_unit_cores) +
                " · ≥ " + formatFrequencyKHz(Thresholds.CPU_HIGH_MIN_KHZ),
        )
        KeyValueRow(
            stringResource(R.string.compat_threshold_ram_min),
            "≥ " + formatBytes(Thresholds.RAM_MIN_BYTES),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.compat_thresholds_note),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
    }
}

@Composable
private fun GamesCard() {
    SectionCard(title = stringResource(R.string.compat_games_title)) {
        Text(
            text = stringResource(R.string.compat_games_body),
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextPrimary,
        )
    }
}
