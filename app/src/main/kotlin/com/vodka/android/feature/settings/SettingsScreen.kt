package com.vodka.android.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vodka.android.BuildConfig
import com.vodka.android.R
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.report.ReportActions
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.ButtonRow
import com.vodka.android.core.ui.InfoNote
import com.vodka.android.core.ui.KeyValueRow
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.SectionCard
import com.vodka.android.core.ui.VodkaButton

private const val REPO_URL = "https://github.com/temu838655-dev/Vodka-android"
private const val UPSTREAM_URL = "https://github.com/skuza-oss/vodka"

@Composable
fun SettingsScreen(
    report: DeviceReport?,
    actions: ReportActions,
    onRefresh: () -> Unit,
    onProbeAgain: () -> Unit,
    onOpenLogs: () -> Unit,
) {
    val context = LocalContext.current
    ScreenScaffold(
        title = stringResource(R.string.nav_settings),
        subtitle = stringResource(R.string.settings_subtitle),
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "report") {
                SectionCard(title = stringResource(R.string.settings_report_title)) {
                    BodyText(stringResource(R.string.settings_report_body))
                    Spacer(Modifier.size(12.dp))
                    ButtonRow {
                        VodkaButton(
                            text = stringResource(R.string.action_save_json),
                            onClick = actions.save,
                            enabled = report != null,
                            modifier = Modifier.weight(1f),
                        )
                        VodkaButton(
                            text = stringResource(R.string.action_share),
                            onClick = actions.share,
                            enabled = report != null,
                            primary = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    VodkaButton(
                        text = stringResource(R.string.action_refresh),
                        onClick = onRefresh,
                        primary = false,
                    )
                }
            }
            item(key = "probe") {
                SectionCard(title = stringResource(R.string.settings_probe_title)) {
                    BodyText(stringResource(R.string.settings_probe_body))
                    Spacer(Modifier.size(12.dp))
                    VodkaButton(
                        text = stringResource(R.string.action_probe_again),
                        onClick = onProbeAgain,
                        primary = false,
                    )
                }
            }
            item(key = "logs") {
                SectionCard(title = stringResource(R.string.screen_logs)) {
                    BodyText(stringResource(R.string.settings_logs_body))
                    Spacer(Modifier.size(12.dp))
                    VodkaButton(
                        text = stringResource(R.string.settings_open_logs),
                        onClick = onOpenLogs,
                        primary = false,
                    )
                }
            }
            item(key = "privacy") {
                SectionCard(title = stringResource(R.string.settings_privacy_title)) {
                    BodyText(stringResource(R.string.settings_privacy_body))
                }
            }
            item(key = "legal") {
                SectionCard(title = stringResource(R.string.settings_legal_title)) {
                    BodyText(stringResource(R.string.settings_legal_body))
                    Spacer(Modifier.size(8.dp))
                    InfoNote(text = stringResource(R.string.settings_legal_notice), tone = VodkaColors.Warn)
                }
            }
            item(key = "about") {
                SectionCard(title = stringResource(R.string.settings_about_title)) {
                    KeyValueRow(stringResource(R.string.settings_version), BuildConfig.VERSION_NAME)
                    KeyValueRow(stringResource(R.string.settings_build_type), BuildConfig.BUILD_TYPE)
                    KeyValueRow(stringResource(R.string.settings_license), "GPL-3.0-or-later")
                    Spacer(Modifier.size(8.dp))
                    ButtonRow {
                        VodkaButton(
                            text = stringResource(R.string.settings_open_repo),
                            onClick = { openUrl(context, REPO_URL) },
                            primary = false,
                            modifier = Modifier.weight(1f),
                        )
                        VodkaButton(
                            text = stringResource(R.string.settings_open_upstream),
                            onClick = { openUrl(context, UPSTREAM_URL) },
                            primary = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = VodkaColors.TextPrimary,
    )
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.settings_no_browser, Toast.LENGTH_SHORT).show()
    }
}
