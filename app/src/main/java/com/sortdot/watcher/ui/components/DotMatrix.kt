package com.sortdot.watcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sortdot.watcher.ui.theme.NothingColors

private object DotMatrixFont {
    // 5 columns x 7 rows encoded as 7 strings of length 5
    val glyphs: Map<Char, List<String>> = mapOf(
        'A' to listOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
        'B' to listOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
        'C' to listOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
        'D' to listOf("11110", "10001", "10001", "10001", "10001", "10001", "11110"),
        'E' to listOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
        'F' to listOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
        'G' to listOf("01110", "10001", "10000", "10111", "10001", "10001", "01110"),
        'H' to listOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
        'I' to listOf("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
        'J' to listOf("00111", "00010", "00010", "00010", "10010", "10010", "01100"),
        'K' to listOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to listOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'M' to listOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        'N' to listOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
        'O' to listOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to listOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'Q' to listOf("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
        'R' to listOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to listOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to listOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to listOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'V' to listOf("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
        'W' to listOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
        'X' to listOf("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
        'Y' to listOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
        'Z' to listOf("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
        '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
        '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
        '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to listOf("01110", "10000", "10000", "11110", "10001", "10001", "01110"),
        '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to listOf("01110", "10001", "10001", "01111", "00001", "00001", "01110"),
        '.' to listOf("00000", "00000", "00000", "00000", "00000", "01100", "01100"),
        ':' to listOf("00000", "01100", "01100", "00000", "01100", "01100", "00000"),
        '-' to listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
        '/' to listOf("00001", "00010", "00010", "00100", "01000", "01000", "10000"),
        ' ' to listOf("00000", "00000", "00000", "00000", "00000", "00000", "00000")
    )
}

@Composable
fun DotMatrixText(
    text: String,
    modifier: Modifier = Modifier,
    dotSize: Dp = 3.dp,
    dotSpacing: Dp = 1.5.dp,
    charSpacing: Dp = 5.dp,
    activeColor: Color = NothingColors.White,
    accentLastDotColor: Color? = null,
    inactiveColor: Color = Color.Transparent
) {
    val upper = text.uppercase()
    val colsPerChar = 5
    val rows = 7

    val cellStep = dotSize + dotSpacing
    val charWidth = cellStep * colsPerChar - dotSpacing
    val totalWidth = if (upper.isEmpty()) 0.dp else {
        charWidth * upper.length + charSpacing * (upper.length - 1)
    }
    val totalHeight = cellStep * rows - dotSpacing

    Spacer(
        modifier = modifier
            .size(width = totalWidth, height = totalHeight)
            .drawWithCache {
                val dotDiameter = dotSize.toPx()
                val radius = dotDiameter / 2f
                val stepPx = cellStep.toPx()
                val charWidthPx = charWidth.toPx()
                val charSpacingPx = charSpacing.toPx()

                val activePoints = ArrayList<Offset>(upper.length * 16)
                val accentPoints = ArrayList<Offset>(4)
                val inactivePoints = if (inactiveColor != Color.Transparent) {
                    ArrayList<Offset>(upper.length * 20)
                } else {
                    null
                }

                upper.forEachIndexed { charIndex, ch ->
                    val glyph = DotMatrixFont.glyphs[ch] ?: DotMatrixFont.glyphs[' ']!!
                    val originX = charIndex * (charWidthPx + charSpacingPx)
                    val isTrailingDot = accentLastDotColor != null &&
                        charIndex == upper.lastIndex &&
                        ch == '.'

                    for (r in 0 until rows) {
                        val rowBits = glyph[r]
                        for (c in 0 until colsPerChar) {
                            val pt = Offset(
                                x = originX + c * stepPx + radius,
                                y = r * stepPx + radius
                            )
                            if (rowBits[c] == '1') {
                                if (isTrailingDot) accentPoints.add(pt) else activePoints.add(pt)
                            } else {
                                inactivePoints?.add(pt)
                            }
                        }
                    }
                }

                onDrawBehind {
                    if (!inactivePoints.isNullOrEmpty()) {
                        drawPoints(
                            points = inactivePoints,
                            pointMode = PointMode.Points,
                            color = inactiveColor,
                            strokeWidth = dotDiameter,
                            cap = StrokeCap.Round
                        )
                    }
                    if (activePoints.isNotEmpty()) {
                        drawPoints(
                            points = activePoints,
                            pointMode = PointMode.Points,
                            color = activeColor,
                            strokeWidth = dotDiameter,
                            cap = StrokeCap.Round
                        )
                    }
                    if (accentLastDotColor != null && accentPoints.isNotEmpty()) {
                        drawPoints(
                            points = accentPoints,
                            pointMode = PointMode.Points,
                            color = accentLastDotColor,
                            strokeWidth = dotDiameter,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

@Composable
fun DotDivider(
    modifier: Modifier = Modifier,
    color: Color = NothingColors.BorderStrong
) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .drawWithCache {
                val step = 7.dp.toPx()
                val diameter = 2.dp.toPx()
                val radius = diameter / 2f
                val y = size.height / 2f
                val points = ArrayList<Offset>((size.width / step).toInt() + 1)
                var x = radius
                while (x < size.width) {
                    points.add(Offset(x, y))
                    x += step
                }
                onDrawBehind {
                    if (points.isNotEmpty()) {
                        drawPoints(
                            points = points,
                            pointMode = PointMode.Points,
                            color = color,
                            strokeWidth = diameter,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

@Composable
fun DotGridBackground(
    modifier: Modifier = Modifier,
    dotColor: Color = Color(0xFF1A1A1A)
) {
    Box(
        modifier = modifier.drawWithCache {
            val step = 12.dp.toPx()
            val diameter = 2.dp.toPx()
            val points = ArrayList<Offset>(
                ((size.width / step).toInt() + 1) * ((size.height / step).toInt() + 1)
            )
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    points.add(Offset(x, y))
                    x += step
                }
                y += step
            }
            onDrawBehind {
                if (points.isNotEmpty()) {
                    drawPoints(
                        points = points,
                        pointMode = PointMode.Points,
                        color = dotColor,
                        strokeWidth = diameter,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}

@Composable
fun PulsingStatusDot(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isActive) {
        Canvas(modifier = modifier.size(10.dp)) {
            drawCircle(
                color = NothingColors.Dim,
                radius = size.minDimension / 2f
            )
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "status_dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Canvas(
        modifier = modifier
            .size(10.dp)
            .graphicsLayer { this.alpha = alpha }
    ) {
        drawCircle(
            color = NothingColors.Red,
            radius = size.minDimension / 2f
        )
    }
}
