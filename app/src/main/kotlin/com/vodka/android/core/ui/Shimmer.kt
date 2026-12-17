package com.vodka.android.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vodka.android.core.theme.VodkaColors

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer-progress",
    )
    val base = VodkaColors.SurfaceHigh
    val highlight = Color(0xFF262A35)
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val width = size.width
                val start = -width + 2f * width * progress
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(base, highlight, base),
                        startX = start,
                        endX = start + width,
                    ),
                )
            },
    )
}

@Composable
fun ShimmerSkeleton(
    modifier: Modifier = Modifier,
    blockHeights: List<Dp> = listOf(180.dp, 96.dp, 96.dp, 140.dp),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        blockHeights.forEach { blockHeight ->
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(blockHeight),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}
