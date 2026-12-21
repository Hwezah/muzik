package com.example.musicclient.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun TonalIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 38.dp,
    iconSize: Dp = 21.dp,
    containerColor: Color = LocalTonalColors.current.surface1,
    iconTint: Color = LocalTonalColors.current.textPrimary
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun RoundedPlayIcon(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.20f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.80f)
            close()
        }
        drawPath(path, color = tint, style = Fill)
        drawPath(path, color = tint, style = Stroke(width = w * 0.14f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

@Composable
fun RoundedPauseIcon(tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.20f
        val barH = h * 0.62f
        val top = (h - barH) / 2f
        val r = CornerRadius(barW / 2f, barW / 2f)
        drawRoundRect(tint, topLeft = Offset(w * 0.24f, top), size = Size(barW, barH), cornerRadius = r)
        drawRoundRect(tint, topLeft = Offset(w * 0.56f, top), size = Size(barW, barH), cornerRadius = r)
    }
}

@Composable
fun RoundedSkipIcon(tint: Color, size: Dp, isNext: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (isNext) {
                moveTo(w * 0.22f, h * 0.26f)
                lineTo(w * 0.60f, h * 0.50f)
                lineTo(w * 0.22f, h * 0.74f)
            } else {
                moveTo(w * 0.78f, h * 0.26f)
                lineTo(w * 0.40f, h * 0.50f)
                lineTo(w * 0.78f, h * 0.74f)
            }
            close()
        }
        drawPath(path, color = tint, style = Fill)
        drawPath(path, color = tint, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        val barW = w * 0.11f
        val barX = if (isNext) w * 0.71f else w * 0.18f
        drawRoundRect(tint, topLeft = Offset(barX, h * 0.23f), size = Size(barW, h * 0.54f), cornerRadius = CornerRadius(barW / 2f, barW / 2f))
    }
}

@Composable
fun DancingBars(
    isPlaying: Boolean,
    color: Color = Color(0xFFF4F4F6),
    barWidth: Dp = 2.5.dp,
    maxHeight: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val h1 by transition.animateFloat(0.28f, 1.0f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val h2 by transition.animateFloat(0.95f, 0.30f, infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val h3 by transition.animateFloat(0.45f, 0.92f, infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            val current = if (isPlaying) frac else 0.30f
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxHeight * current)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
fun SquircleCover(
    artworkUrl: String?,
    fallbackColors: List<Color>,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    showDancingBars: Boolean = false,
    isPlaying: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(fallbackColors)),
        contentAlignment = Alignment.Center
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.42f)
                    .clip(RoundedCornerShape(cornerRadius / 2))
                    .background(Color.White.copy(alpha = 0.065f))
            )
        }

        // Dancing bars sit directly on the artwork with ZERO background
        if (showDancingBars) {
            DancingBars(isPlaying = isPlaying, color = Color(0xFFF4F4F6))
        }
    }
}
