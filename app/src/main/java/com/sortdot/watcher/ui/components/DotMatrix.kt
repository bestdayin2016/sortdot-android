package com.sortdot.watcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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

    Canvas(
        modifier = modifier.size(width = totalWidth, height = totalHeight)
    ) {
        val radius = dotSize.toPx() / 2f
        val stepPx = cellStep.toPx()
        val charWidthPx = charWidth.toPx()
        val charSpacingPx = charSpacing.toPx()

        upper.forEachIndexed { charIndex, ch ->
            val glyph = DotMatrixFont.glyphs[ch] ?: DotMatrixFont.glyphs[' ']!!
            val originX = charIndex * (charWidthPx + charSpacingPx)
            val isTrailingDot = accentLastDotColor != null &&
                charIndex == upper.lastIndex &&
                ch == '.'
            val onColor = if (isTrailingDot) accentLastDotColor!! else activeColor

            for (r in 0 until rows) {
                val rowBits = glyph[r]
                for (c in 0 until colsPerChar) {
                    val isOn = rowBits[c] == '1'
                    val color = if (isOn) onColor else inactiveColor
                    if (color != Color.Transparent) {
                        drawCircle(
                            color = color,
                            radius = radius,
                            center = Offset(
                                x = originX + c * stepPx + radius,
                                y = r * stepPx + radius
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DotDivider(
    modifier: Modifier = Modifier,
    color: Color = NothingColors.BorderStrong
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
    ) {
        val step = 7.dp.toPx()
        val radius = 1.dp.toPx()
        var x = radius
        val y = size.height / 2f
        while (x < size.width) {
            drawCircle(color = color, radius = radius, center = Offset(x, y))
            x += step
        }
    }
}

@Composable
fun DotGridBackground(
    modifier: Modifier = Modifier,
    dotColor: Color = Color(0xFF1A1A1A)
) {
    Canvas(modifier = modifier) {
        val step = 12.dp.toPx()
        val radius = 1.dp.toPx()
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun PulsingStatusDot(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "status_dot")
    val alpha by transition.animateFloat(
        initialValue = if (isActive) 1f else 0.4f,
        targetValue = if (isActive) 0.35f else 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Canvas(modifier = modifier.size(10.dp)) {
        val color = if (isActive) {
            NothingColors.Red.copy(alpha = alpha)
        } else {
            NothingColors.Dim
        }
        drawCircle(
            color = color,
            radius = size.minDimension / 2f
        )
    }
}
