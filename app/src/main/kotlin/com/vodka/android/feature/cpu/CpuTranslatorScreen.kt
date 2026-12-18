package com.vodka.android.feature.cpu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.CpuReport
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.UiState
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton
import com.vodka.android.core.ui.formatBytes

private const val PAGE_SIZE_4K = 4096L
private const val PAGE_SIZE_16K = 16384L

@Composable
fun CpuTranslatorScreen(
    state: UiState<DeviceReport>,
    onRetry: () -> Unit,
    onOpenFeasibility: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenScaffold(
        title = stringResource(R.string.screen_cpu),
        subtitle = stringResource(R.string.cpu_translator_subtitle),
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
                item(key = "status") {
                    SectionCard(
                        title = stringResource(R.string.cpu_translator_status_title),
                        trailing = {
                            StatusChip(
                                text = stringResource(R.string.tool_status_not_implemented),
                                color = VodkaColors.Neutral,
                            )
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.cpu_translator_status_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VodkaColors.TextPrimary,
                        )
                    }
                }
                item(key = "host") { HostCard(report.cpu) }
                item(key = "candidates") {
                    SectionCard(title = stringResource(R.string.cpu_translator_candidates_title)) {
                        Text(
                            text = stringResource(R.string.cpu_translator_candidates_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VodkaColors.TextPrimary,
                        )
                    }
                }
                item(key = "gate") {
                    SectionCard(title = stringResource(R.string.cpu_translator_gate_title)) {
                        Text(
                            text = stringResource(R.string.cpu_translator_gate_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VodkaColors.TextPrimary,
                        )
                        Spacer(Modifier.size(12.dp))
                        VodkaButton(
                            text = stringResource(R.string.feasibility_open),
                            onClick = onOpenFeasibility,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HostCard(cpu: CpuReport) {
    val yes = stringResource(R.string.value_yes)
    val no = stringResource(R.string.value_no)
    val unknown = stringResource(R.string.value_unknown)
    SectionCard(title = stringResource(R.string.cpu_translator_host_title)) {
        KeyValueRow(stringResource(R.string.cpu_primary_abi), cpu.primaryAbi.ifBlank { unknown }, mono = true)
        KeyValueRow(stringResource(R.string.cpu_translator_arm64), if (cpu.supportsArm64) yes else no)
        KeyValueRow(stringResource(R.string.cpu_process_64bit), if (cpu.appProcessIs64Bit) yes else no)
        val pageSize = cpu.pageSizeBytes
        KeyValueRow(
            stringResource(R.string.cpu_page_size),
            if (pageSize != null) formatBytes(pageSize) else unknown,
        )
        KeyValueRow(stringResource(R.string.cpu_feature_neon), if (cpu.hasFeature("asimd")) yes else no)
        KeyValueRow(stringResource(R.string.cpu_feature_atomics), if (cpu.hasFeature("atomics")) yes else no)
        KeyValueRow(stringResource(R.string.cpu_feature_dotprod), if (cpu.hasFeature("asimddp")) yes else no)
        KeyValueRow(stringResource(R.string.cpu_feature_sve), if (cpu.hasFeature("sve")) yes else no)
        when (pageSize) {
            PAGE_SIZE_16K -> InfoNote(text = stringResource(R.string.cpu_translator_page16k_note))
            PAGE_SIZE_4K -> InfoNote(text = stringResource(R.string.cpu_translator_page4k_note))
            else -> Unit
        }
    }
}
