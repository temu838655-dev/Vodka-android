package com.vodka.android.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vodka.android.R
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.BentoCard
import com.vodka.android.core.ui.EmptyPanel
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.StatusChip
import com.vodka.android.core.ui.UiStateHost
import com.vodka.android.core.ui.VodkaButton

@Composable
fun LibraryScreen(viewModel: LibraryViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) viewModel.addFolder(uri)
    }

    ScreenScaffold(
        title = stringResource(R.string.nav_library),
        subtitle = stringResource(R.string.library_subtitle),
    ) {
        UiStateHost(
            state = state,
            onRetry = viewModel::load,
            modifier = Modifier.weight(1f),
            empty = {
                EmptyPanel(
                    title = stringResource(R.string.library_empty_title),
                    body = stringResource(R.string.library_empty_body),
                    actionLabel = stringResource(R.string.library_pick_folder),
                    onAction = { picker.launch(null) },
                )
            },
        ) { folders ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "legal") {
                    InfoNote(text = stringResource(R.string.library_legal_note), tone = VodkaColors.Warn)
                }
                items(items = folders, key = { it.uri }) { folder ->
                    FolderCard(folder = folder, onRemove = { viewModel.removeFolder(folder.uri) })
                }
                item(key = "add") {
                    VodkaButton(
                        text = stringResource(R.string.library_pick_another),
                        onClick = { picker.launch(null) },
                        primary = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderCard(folder: LibraryFolder, onRemove: () -> Unit) {
    BentoCard {
        Text(
            text = folder.name,
            style = MaterialTheme.typography.titleMedium,
            color = VodkaColors.TextPrimary,
        )
        Spacer(Modifier.size(4.dp))
        val count = folder.entryCount
        Text(
            text = if (folder.accessible && count != null) {
                stringResource(R.string.library_entry_count) + " " + count
            } else {
                stringResource(R.string.library_inaccessible)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (folder.accessible) VodkaColors.TextSecondary else VodkaColors.Warn,
        )
        Spacer(Modifier.size(10.dp))
        StatusChip(
            text = stringResource(R.string.library_not_checked),
            color = VodkaColors.Neutral,
        )
        Spacer(Modifier.size(12.dp))
        VodkaButton(
            text = stringResource(R.string.library_remove),
            onClick = onRemove,
            primary = false,
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = stringResource(R.string.library_remove_hint),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextSecondary,
        )
    }
}
