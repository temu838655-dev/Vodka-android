package com.vodka.android.feature.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vodka.android.R
import com.vodka.android.core.report.AppLog
import com.vodka.android.core.report.LogEntry
import com.vodka.android.core.report.LogLevel
import com.vodka.android.core.report.ReportIo
import com.vodka.android.core.theme.MonoStyle
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.ui.ButtonRow
import com.vodka.android.core.ui.EmptyPanel
import com.vodka.android.core.ui.ScreenScaffold
import com.vodka.android.core.ui.VodkaButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(onBack: () -> Unit) {
    val entries by AppLog.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.logs_share_chooser)
    val subject = stringResource(R.string.logs_share_subject)

    ScreenScaffold(
        title = stringResource(R.string.screen_logs),
        subtitle = stringResource(R.string.logs_subtitle),
        onBack = onBack,
    ) {
        if (entries.isEmpty()) {
            EmptyPanel(
                title = stringResource(R.string.logs_empty_title),
                body = stringResource(R.string.logs_empty_body),
                actionLabel = stringResource(R.string.action_back),
                onAction = onBack,
                modifier = Modifier.weight(1f),
            )
        } else {
            ButtonRow(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                VodkaButton(
                    text = stringResource(R.string.action_share),
                    onClick = { ReportIo.share(context, chooserTitle, subject, AppLog.asText()) },
                    modifier = Modifier.weight(1f),
                )
                VodkaButton(
                    text = stringResource(R.string.logs_clear),
                    onClick = { AppLog.clear() },
                    primary = false,
                    modifier = Modifier.weight(1f),
                )
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(items = entries.asReversed()) { entry -> LogLine(entry) }
            }
        }
    }
}

@Composable
private fun LogLine(entry: LogEntry) {
    val color: Color = when (entry.level) {
        LogLevel.DEBUG -> VodkaColors.Neutral
        LogLevel.INFO -> VodkaColors.Accent
        LogLevel.WARN -> VodkaColors.Warn
        LogLevel.ERROR -> VodkaColors.Error
    }
    val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(entry.timeMs))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = time,
            modifier = Modifier.width(62.dp),
            style = MonoStyle,
            color = VodkaColors.TextSecondary,
        )
        Text(
            text = entry.level.name.first().toString(),
            modifier = Modifier.width(12.dp),
            style = MonoStyle,
            color = color,
        )
        Text(
            text = entry.tag + ": " + entry.message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = VodkaColors.TextPrimary,
        )
    }
}
