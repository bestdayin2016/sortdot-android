package com.sortdot.watcher.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sortdot.watcher.model.FileCategory
import com.sortdot.watcher.ui.theme.NothingColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CategoryNothingIcon(
    category: FileCategory,
    tint: Color,
    accent: Color = NothingColors.Red,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (category) {
            FileCategory.IMAGES -> {
                // Minimalist frame + mountain + dot sun
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.16f),
                    size = Size(w * 0.76f, h * 0.68f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = stroke
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.08f,
                    center = Offset(w * 0.34f, h * 0.38f)
                )
                val path = Path().apply {
                    moveTo(w * 0.18f, h * 0.72f)
                    lineTo(w * 0.44f, h * 0.50f)
                    lineTo(w * 0.60f, h * 0.64f)
                    lineTo(w * 0.72f, h * 0.54f)
                    lineTo(w * 0.84f, h * 0.72f)
                }
                drawPath(path, color = tint, style = stroke)
            }

            FileCategory.VIDEOS -> {
                // Minimalist frame + play triangle + corner dot
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.18f),
                    size = Size(w * 0.80f, h * 0.64f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = stroke
                )
                val play = Path().apply {
                    moveTo(w * 0.41f, h * 0.36f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.41f, h * 0.64f)
                    close()
                }
                drawPath(play, color = tint, style = stroke)
                drawCircle(
                    color = accent,
                    radius = w * 0.065f,
                    center = Offset(w * 0.78f, h * 0.30f)
                )
            }

            FileCategory.DOCUMENTS -> {
                // Clean page outline + dotted text lines + red corner dot
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.10f),
                    size = Size(w * 0.60f, h * 0.80f),
                    cornerRadius = CornerRadius(2.5.dp.toPx()),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.34f, h * 0.34f),
                    end = Offset(w * 0.66f, h * 0.34f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.34f, h * 0.50f),
                    end = Offset(w * 0.66f, h * 0.50f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.34f, h * 0.66f),
                    end = Offset(w * 0.52f, h * 0.66f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accent,
                    radius = w * 0.06f,
                    center = Offset(w * 0.64f, h * 0.66f)
                )
            }

            FileCategory.COMPRESSED -> {
                // Archive box + dot-matrix zipper teeth
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.14f),
                    size = Size(w * 0.68f, h * 0.72f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = stroke
                )
                val dotRadius = w * 0.045f
                val teethY = listOf(0.28f, 0.42f, 0.56f, 0.70f)
                teethY.forEachIndexed { idx, yFrac ->
                    val xFrac = if (idx % 2 == 0) 0.45f else 0.55f
                    drawCircle(
                        color = if (idx == 0) accent else tint,
                        radius = dotRadius,
                        center = Offset(w * xFrac, h * yFrac)
                    )
                }
            }

            FileCategory.AUDIO -> {
                // Nothing-style dot equalizer columns
                val cols = listOf(0.24f to 2, 0.41f to 4, 0.59f to 3, 0.76f to 2)
                val dotR = w * 0.055f
                cols.forEachIndexed { colIdx, (xFrac, count) ->
                    for (i in 0 until count) {
                        val yFrac = 0.74f - i * 0.16f
                        drawCircle(
                            color = if (colIdx == 1 && i == count - 1) accent else tint,
                            radius = dotR,
                            center = Offset(w * xFrac, h * yFrac)
                        )
                    }
                }
            }

            FileCategory.APKS -> {
                // Modular 2x2 dot-grid installer icon
                val dotR = w * 0.09f
                val coords = listOf(
                    Offset(w * 0.34f, h * 0.34f),
                    Offset(w * 0.66f, h * 0.34f),
                    Offset(w * 0.34f, h * 0.66f),
                    Offset(w * 0.66f, h * 0.66f)
                )
                coords.forEachIndexed { idx, center ->
                    if (idx == 1) {
                        drawCircle(color = accent, radius = dotR, center = center)
                    } else {
                        drawCircle(color = tint, radius = dotR, center = center, style = stroke)
                    }
                }
            }

            FileCategory.MISCELLANEOUS -> {
                // Minimalist tray + 3-dot ellipsis
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.22f),
                    size = Size(w * 0.72f, h * 0.56f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = stroke
                )
                val dotR = w * 0.06f
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.33f, h * 0.50f))
                drawCircle(color = accent, radius = dotR, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(color = tint, radius = dotR, center = Offset(w * 0.67f, h * 0.50f))
            }
        }
    }
}

@Composable
fun NothingPowerRingIcon(
    isActive: Boolean,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val rotation = if (isActive) {
        val transition = rememberInfiniteTransition(label = "power_ring_spin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "power_ring_angle"
        )
        angle
    } else {
        0f
    }

    Box(modifier = modifier.size(size)) {
        // Rotating outer 16-dot ring
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
        ) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension * 0.44f
            val dotCount = 16
            val dotRadius = 1.7.dp.toPx()

            for (i in 0 until dotCount) {
                val angle = (2.0 * Math.PI * i / dotCount) - Math.PI / 2.0
                val x = center.x + (outerR * cos(angle)).toFloat()
                val y = center.y + (outerR * sin(angle)).toFloat()
                val color = if (isActive) {
                    if (i % 2 == 0) NothingColors.Red else NothingColors.White
                } else {
                    NothingColors.Dim
                }
                drawCircle(color = color, radius = dotRadius, center = Offset(x, y))
            }
        }

        // Stationary inner power glyph
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val innerR = this.size.minDimension * 0.22f
            val glyphColor = if (isActive) NothingColors.White else NothingColors.Muted
            drawArc(
                color = glyphColor,
                startAngle = -55f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(center.x - innerR, center.y - innerR),
                size = Size(innerR * 2, innerR * 2),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawLine(
                color = if (isActive) NothingColors.Red else glyphColor,
                start = Offset(center.x, center.y - innerR * 1.15f),
                end = Offset(center.x, center.y - innerR * 0.1f),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
