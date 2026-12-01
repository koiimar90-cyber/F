package com.myschedule.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Основная тема: чёрный фон, графитовые карточки, белые акценты.
private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF), onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF2A2A2E), onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFC7C7CC), onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF26262A), onSecondaryContainer = Color(0xFFF5F5F7),
    tertiary = Color(0xFF8E8E93), onTertiary = Color(0xFF000000),
    background = Color(0xFF000000), onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF000000), onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1C1C1F), onSurfaceVariant = Color(0xFF9B9BA3),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0C0C0E),
    surfaceContainer = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF1A1A1D),
    surfaceContainerHighest = Color(0xFF242428),
    outline = Color(0xFF48484E), outlineVariant = Color(0xFF2A2A2E),
    error = Color(0xFFFF6B6B), onError = Color(0xFF000000),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0B0B0C), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E4E8), onPrimaryContainer = Color(0xFF0B0B0C),
    secondary = Color(0xFF3A3A3F), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9E9ED), onSecondaryContainer = Color(0xFF0B0B0C),
    tertiary = Color(0xFF6B6B72), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F4F6), onBackground = Color(0xFF0B0B0C),
    surface = Color(0xFFF4F4F6), onSurface = Color(0xFF0B0B0C),
    surfaceVariant = Color(0xFFE9E9ED), onSurfaceVariant = Color(0xFF6B6B72),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F9FB),
    surfaceContainer = Color(0xFFF1F1F4),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE9E9ED),
    outline = Color(0xFFA5A5AC), outlineVariant = Color(0xFFE0E0E5),
    error = Color(0xFFD93636), onError = Color(0xFFFFFFFF),
)

val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp),
)

/** Крупный таймер: тонкий шрифт и моноширинные цифры, чтобы текст не «прыгал». */
val TimerTextStyle = TextStyle(
    fontSize = 60.sp,
    lineHeight = 64.sp,
    fontWeight = FontWeight.Light,
    letterSpacing = (-1).sp,
    fontFeatureSettings = "tnum",
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MyScheduleTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
