package com.vodka.android.feature.runtime

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.hwprobe.MemoryProbe
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.EmptyPanel
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.formatBytes

@Composable
fun RuntimeScreen(
    onOpenCompat: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val freeBytes = remember(context) { MemoryProbe.freeInternalBytes(context) }
    ScreenScaffold(
        title = stringResource(R.string.screen_runtime),
        subtitle = stringResource(R.string.runtime_subtitle),
        onBack = onBack,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SectionCard(
                title = stringResource(R.string.runtime_status_title),
                trailing = {
                    StatusChip(
                        text = stringResource(R.string.tool_status_not_implemented),
                        color = VodkaColors.Neutral,
                    )
                },
            ) {
                KeyValueRow(stringResource(R.string.runtime_installed_count), "0")
                KeyValueRow(
                    stringResource(R.string.runtime_free_storage),
                    if (freeBytes != null) formatBytes(freeBytes) else stringResource(R.string.value_unknown),
                )
            }
        }
        EmptyPanel(
            title = stringResource(R.string.runtime_empty_title),
            body = stringResource(R.string.runtime_empty_body),
            actionLabel = stringResource(R.string.runtime_empty_action),
            onAction = onOpenCompat,
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
        )
    }
}
