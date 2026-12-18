package com.vodka.android.feature.feasibility

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.feasibility.CheckId
import com.vodka.android.core.feasibility.CheckResult
import com.vodka.android.core.feasibility.CheckStatus
import com.vodka.android.core.feasibility.FeasibilityAssessor
import com.vodka.android.core.feasibility.FeasibilityProbe
import com.vodka.android.core.feasibility.FeasibilityReport
import com.vodka.android.core.feasibility.FeasibilityThresholds
import com.vodka.android.core.feasibility.GateVerdict
import com.vodka.android.core.model.UiState
import com.vodka.android.core.report.ReportActions
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.ButtonRow
import com.vodka.android.core.ui.EmptyPanel
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton
import com.vodka.android.core.ui.formatBytes
import com.vodka.android.core.ui.oneDecimal
import com.vodka.android.core.ui.twoDecimals
import java.text.DateFormat
import java.util.Date

@Composable
fun FeasibilityScreen(
    state: UiState<FeasibilityReport>,
    actions: ReportActions,
    onRun: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        title = stringResource(R.string.screen_feasibility),
        subtitle = stringResource(R.string.feasibility_subtitle),
        onBack = onBack,
    ) {
        UiStateHost(
            state = state,
            onRetry = onRun,
            modifier = Modifier.weight(1f),
            empty = {
                EmptyPanel(
                    title = stringResource(R.string.feasibility_empty_title),
                    body = stringResource(R.string.feasibility_empty_body),
                    actionLabel = stringResource(R.string.feasibility_run),
                    onAction = onRun,
                )
            },
        ) { report ->
            ReportContent(report = report, actions = actions, onRun = onRun)
        }
    }
}

@Composable
private fun ReportContent(report: FeasibilityReport, actions: ReportActions, onRun: () -> Unit) {
    val assessment = FeasibilityAssessor.assess(report)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "verdict") {
            SectionCard(
                title = stringResource(R.string.feasibility_verdict_title),
                trailing = {
                    StatusChip(
                        text = stringResource(assessment.verdict.labelRes()),
                        color = assessment.verdict.color(),
                    )
                },
            ) {
                Text(
                    text = stringResource(assessment.verdict.bodyRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VodkaColors.TextPrimary,
                )
            }
        }
        item(key = "checks") {
            SectionCard(title = stringResource(R.string.feasibility_checks_title)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    assessment.checks.forEach { check ->
                        CheckRow(check = check, report = report)
                    }
                }
            }
        }
        item(key = "address") { AddressSpaceCard(report.probe) }
        item(key = "reference") { ReferenceCard(report.probe) }
        item(key = "meta") { MetaCard(report) }
        item(key = "notice") {
            InfoNote(text = stringResource(R.string.feasibility_notice_text))
        }
        item(key = "actions") {
            ButtonRow {
                VodkaButton(
                    text = stringResource(R.string.feasibility_run_again),
                    onClick = onRun,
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
}

@Composable
private fun CheckRow(check: CheckResult, report: FeasibilityReport) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(check.id.titleRes()),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = VodkaColors.TextPrimary,
            )
            StatusChip(text = stringResource(check.status.labelRes()), color = check.status.color())
        }
        Text(
            text = checkDetail(check.id, report),
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextSecondary,
        )
    }
}

@Composable
private fun checkDetail(id: CheckId, report: FeasibilityReport): String {
    val probe = report.probe
    return when (id) {
        CheckId.EXEC_MEMORY -> execDetail(probe)
        CheckId.ADDRESS_SPACE -> stringResource(
            R.string.feasibility_address_detail,
            probe.addressSpace.largestOkGiB,
            FeasibilityThresholds.ADDRESS_SPACE_MIN_GIB,
        )
        CheckId.RAM_REFERENCE -> stringResource(
            R.string.feasibility_ram_detail,
            formatBytes(report.totalRamBytes),
            formatBytes(FeasibilityThresholds.RAM_REFERENCE_BYTES),
            twoDecimals(FeasibilityAssessor.ramFractionOfReference(report.totalRamBytes)),
        ) + " " + stringResource(R.string.feasibility_ram_reference_note)
    }
}

@Composable
private fun execDetail(probe: FeasibilityProbe): String {
    val exec = probe.execMemory
    val main = when {
        !exec.supportedArch -> stringResource(R.string.feasibility_exec_unsupported)
        !exec.mmapRw -> stringResource(R.string.feasibility_exec_mmap_failed, exec.mmapRwErrno)
        !exec.mprotectRx -> stringResource(R.string.feasibility_exec_mprotect_failed, exec.mprotectRxErrno)
        exec.returnValue != FeasibilityThresholds.EXEC_EXPECTED_RETURN ->
            stringResource(R.string.feasibility_exec_wrong_result, exec.returnValue)
        else -> stringResource(R.string.feasibility_exec_ok, exec.returnValue)
    }
    if (!exec.supportedArch) return main
    val rwx = if (exec.rwxMapped) {
        stringResource(R.string.value_yes)
    } else {
        stringResource(R.string.value_no) + " (" + exec.rwxErrno + ")"
    }
    return main + "\n" + stringResource(R.string.feasibility_exec_rwx) + ": " + rwx
}

@Composable
private fun AddressSpaceCard(probe: FeasibilityProbe) {
    val space = probe.addressSpace
    SectionCard(title = stringResource(R.string.feasibility_address_title)) {
        space.attempts.forEach { attempt ->
            KeyValueRow(
                label = "${attempt.gib} GiB",
                value = stringResource(if (attempt.ok) R.string.value_yes else R.string.value_no),
            )
        }
        KeyValueRow(
            label = stringResource(R.string.feasibility_address_limit),
            value = if (space.rlimitAsBytes < 0L) {
                stringResource(R.string.feasibility_unlimited)
            } else {
                formatBytes(space.rlimitAsBytes)
            },
        )
    }
}

@Composable
private fun ReferenceCard(probe: FeasibilityProbe) {
    val memcpy = probe.memcpy
    val scalar = probe.scalar
    val unknown = stringResource(R.string.value_unknown)
    SectionCard(title = stringResource(R.string.feasibility_reference_title)) {
        KeyValueRow(
            label = stringResource(R.string.feasibility_memcpy),
            value = if (memcpy.ok) {
                stringResource(R.string.feasibility_memcpy_value, oneDecimal(memcpy.mibPerSec))
            } else {
                unknown
            },
        )
        val seconds = scalar.millis / 1000.0
        KeyValueRow(
            label = stringResource(R.string.feasibility_scalar),
            value = if (seconds > 0.0) {
                stringResource(
                    R.string.feasibility_scalar_value,
                    oneDecimal(scalar.iterations.toDouble() / 1_000_000.0 / seconds),
                )
            } else {
                unknown
            },
        )
        KeyValueRow(
            label = stringResource(R.string.feasibility_scalar_time),
            value = stringResource(R.string.feasibility_scalar_time_value, oneDecimal(scalar.millis)),
        )
        InfoNote(
            text = stringResource(R.string.feasibility_reference_note),
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun MetaCard(report: FeasibilityReport) {
    val probe = report.probe
    SectionCard(title = stringResource(R.string.feasibility_meta_title)) {
        KeyValueRow(stringResource(R.string.feasibility_arch), probe.arch, mono = true)
        KeyValueRow(stringResource(R.string.cpu_page_size), formatBytes(probe.pageSizeBytes))
        KeyValueRow(stringResource(R.string.mem_total), formatBytes(report.totalRamBytes))
        KeyValueRow(stringResource(R.string.mem_available), formatBytes(report.availableRamBytes))
        KeyValueRow(
            stringResource(R.string.report_generated_at),
            DateFormat.getDateTimeInstance().format(Date(report.generatedAtEpochMs)),
        )
        KeyValueRow(stringResource(R.string.report_app_version), report.appVersion, mono = true)
    }
}

@StringRes
private fun CheckId.titleRes(): Int = when (this) {
    CheckId.EXEC_MEMORY -> R.string.check_exec_memory
    CheckId.ADDRESS_SPACE -> R.string.check_address_space
    CheckId.RAM_REFERENCE -> R.string.check_ram_reference
}

@StringRes
private fun CheckStatus.labelRes(): Int = when (this) {
    CheckStatus.PASS -> R.string.req_passed
    CheckStatus.FAIL -> R.string.req_failed
    CheckStatus.UNKNOWN -> R.string.level_unmeasured
}

private fun CheckStatus.color(): Color = when (this) {
    CheckStatus.PASS -> VodkaColors.Ok
    CheckStatus.FAIL -> VodkaColors.Error
    CheckStatus.UNKNOWN -> VodkaColors.Neutral
}

@StringRes
private fun GateVerdict.labelRes(): Int = when (this) {
    GateVerdict.BLOCKED -> R.string.verdict_blocked
    GateVerdict.INCONCLUSIVE -> R.string.verdict_inconclusive
    GateVerdict.NO_BLOCKER_FOUND -> R.string.verdict_no_blocker
}

@StringRes
private fun GateVerdict.bodyRes(): Int = when (this) {
    GateVerdict.BLOCKED -> R.string.feasibility_verdict_blocked_body
    GateVerdict.INCONCLUSIVE -> R.string.feasibility_verdict_inconclusive_body
    GateVerdict.NO_BLOCKER_FOUND -> R.string.feasibility_verdict_no_blocker_body
}

private fun GateVerdict.color(): Color = when (this) {
    GateVerdict.BLOCKED -> VodkaColors.Error
    GateVerdict.INCONCLUSIVE -> VodkaColors.Warn
    GateVerdict.NO_BLOCKER_FOUND -> VodkaColors.Accent
}
