package com.programmer.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NavyPrimary = Color(0xFFE6EDF3)
val SkyAccent = Color(0xFF58A6FF)
val SkyContainer = Color(0xFF0C2D4D)
val EmeraldSuccess = Color(0xFF3FB950)
val EmeraldContainer = Color(0xFF0F2E1D)
val AmberWarning = Color(0xFFD29922)
val AmberContainer = Color(0xFF332701)
val RoseError = Color(0xFFF85149)
val RoseContainer = Color(0xFF3D1214)
val SurfaceLight = Color(0xFF0D1117)
val CardWhite = Color(0xFF161B22)
val BorderSlate = Color(0xFF30363D)
val TextPrimary = Color(0xFFE6EDF3)
val TextSecondary = Color(0xFF8B949E)

// Code block colors
val CodeBackground = Color(0xFF0D1117)
val CodeHeaderBackground = Color(0xFF161B22)
val CodeTextColor = Color(0xFFE6EDF3)
val CodeLineNumberColor = Color(0xFF6E7681)
val CodeAccent = Color(0xFF58A6FF)

private val AppColorScheme = darkColorScheme(
    primary = SkyAccent,
    onPrimary = Color(0xFF0D1117),
    primaryContainer = SkyContainer,
    onPrimaryContainer = Color(0xFFCAE8FF),
    secondary = Color(0xFFA371F7),
    onSecondary = Color.White,
    background = SurfaceLight,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF21262D),
    onSurfaceVariant = TextSecondary,
    error = RoseError,
    errorContainer = RoseContainer,
    onErrorContainer = Color(0xFFFFDAD6),
    outline = BorderSlate
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 21.sp,
        lineHeight = 29.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 17.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Normal,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal,
        color = TextSecondary
    ),
    labelLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    )
)

val CodeTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 14.sp,
    lineHeight = 21.sp,
    color = CodeTextColor
)

@Composable
fun ProgrammerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        content = content
    )
}
