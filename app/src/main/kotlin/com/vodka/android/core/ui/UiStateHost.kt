package com.vodka.android.core.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vodka.android.R
import com.vodka.android.core.model.UiState
import com.vodka.android.core.theme.VodkaColors

private enum class UiKind { Loading, Empty, Error, Content }

private fun UiState<*>.kind(): UiKind = when (this) {
    is UiState.Loading -> UiKind.Loading
    is UiState.Empty -> UiKind.Empty
    is UiState.Error -> UiKind.Error
    is UiState.Success -> UiKind.Content
}

@Composable
fun <T> UiStateHost(
    state: UiState<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    loading: @Composable () -> Unit = { ShimmerSkeleton() },
    empty: @Composable () -> Unit = { GenericEmptyPanel() },
    content: @Composable (T) -> Unit,
) {
    Crossfade(
        targetState = state.kind(),
        modifier = modifier,
        animationSpec = tween(durationMillis = 220),
        label = "ui-state",
    ) { kind ->
        when (kind) {
            UiKind.Loading -> loading()
            UiKind.Empty -> empty()
            UiKind.Error -> ErrorPanel(
                detail = (state as? UiState.Error)?.detail,
                onRetry = onRetry,
            )
            UiKind.Content -> {
                if (state is UiState.Success) content(state.data)
            }
        }
    }
}

@Composable
fun ErrorPanel(
    detail: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = VodkaColors.Error,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.size(12.dp))
        Text(
            text = stringResource(R.string.error_title),
            style = MaterialTheme.typography.titleMedium,
            color = VodkaColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        if (!detail.isNullOrBlank()) {
            Spacer(Modifier.size(6.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = VodkaColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.size(20.dp))
        VodkaButton(text = stringResource(R.string.action_retry), onClick = onRetry)
    }
}

@Composable
fun EmptyPanel(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyIllustration()
        Spacer(Modifier.size(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = VodkaColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(20.dp))
        VodkaButton(text = actionLabel, onClick = onAction)
    }
}

@Composable
private fun GenericEmptyPanel() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyIllustration()
        Spacer(Modifier.size(16.dp))
        Text(
            text = stringResource(R.string.empty_generic_title),
            style = MaterialTheme.typography.titleMedium,
            color = VodkaColors.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = stringResource(R.string.empty_generic_body),
            style = MaterialTheme.typography.bodyMedium,
            color = VodkaColors.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun EmptyIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(120.dp)) {
        val stroke = 2.dp.toPx()
        val dash = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
        drawRoundRect(
            color = VodkaColors.Outline,
            topLeft = Offset(stroke, size.height * 0.24f),
            size = Size(size.width - 2f * stroke, size.height * 0.64f),
            cornerRadius = CornerRadius(18.dp.toPx()),
            style = Stroke(width = stroke, pathEffect = dash),
        )
        drawRoundRect(
            color = VodkaColors.Outline,
            topLeft = Offset(size.width * 0.12f, size.height * 0.10f),
            size = Size(size.width * 0.30f, size.height * 0.16f),
            cornerRadius = CornerRadius(8.dp.toPx()),
            style = Stroke(width = stroke),
        )
        val center = Offset(size.width / 2f, size.height * 0.58f)
        val arm = size.width * 0.12f
        drawLine(
            color = VodkaColors.Accent,
            start = Offset(center.x - arm, center.y),
            end = Offset(center.x + arm, center.y),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = VodkaColors.Accent,
            start = Offset(center.x, center.y - arm),
            end = Offset(center.x, center.y + arm),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
