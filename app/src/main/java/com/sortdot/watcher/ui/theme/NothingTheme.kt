package com.sortdot.watcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object NothingColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0C0C0C)
    val SurfaceElevated = Color(0xFF141414)
    val Border = Color(0xFF232323)
    val BorderStrong = Color(0xFF383838)
    val White = Color(0xFFF4F4F4)
    val Muted = Color(0xFF828282)
    val Dim = Color(0xFF363636)
    val Red = Color(0xFFD71921)
    val RedSoft = Color(0x29D71921)
}

private val NothingColorScheme = darkColorScheme(
    primary = NothingColors.Red,
    onPrimary = NothingColors.White,
    background = NothingColors.Black,
    onBackground = NothingColors.White,
    surface = NothingColors.Surface,
    onSurface = NothingColors.White,
    surfaceVariant = NothingColors.SurfaceElevated,
    onSurfaceVariant = NothingColors.Muted,
    outline = NothingColors.Border
)

private val NothingTypography = Typography(
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        letterSpacing = 1.4.sp,
        color = NothingColors.White
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 0.4.sp,
        color = NothingColors.White
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.2.sp,
        color = NothingColors.Muted
    )
)

@Composable
fun NothingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NothingColorScheme,
        typography = NothingTypography,
        content = content
    )
}
