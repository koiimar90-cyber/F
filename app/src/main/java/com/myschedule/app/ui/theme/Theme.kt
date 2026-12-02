package com.myschedule.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myschedule.app.data.AppStyle

val LocalTokens = compositionLocalOf { tokensFor(AppStyle.GRAPHITE, true) }
val LocalLiveBackground = compositionLocalOf { true }

object AppTheme {
    val tokens: StyleTokens
        @Composable get() = LocalTokens.current
}

/** Заголовки в некоторых стилях набираются заглавными. */
@Composable
fun headText(s: String): String = if (AppTheme.tokens.upperHeadings) s.uppercase() else s

@Composable
fun buttonShape() = RoundedCornerShape(AppTheme.tokens.radius.coerceAtMost(20).dp)

@Composable
fun timerTextStyle(): TextStyle {
    val t = AppTheme.tokens
    val mono = t.heading == HeadingKind.MONO
    return TextStyle(
        fontFamily = t.headFamily,
        fontSize = if (mono) 52.sp else 62.sp,
        lineHeight = 68.sp,
        fontWeight = when (t.heading) {
            HeadingKind.HEAVY, HeadingKind.HEAVY_ITALIC -> FontWeight.ExtraBold
            HeadingKind.MONO -> FontWeight.Medium
            else -> FontWeight.Light
        },
        fontStyle = if (t.heading == HeadingKind.HEAVY_ITALIC) FontStyle.Italic else FontStyle.Normal,
        letterSpacing = (-1).sp,
        fontFeatureSettings = "tnum",
    )
}

@Composable
private fun anim(c: Color): Color = animateColorAsState(c, tween(450), label = "token").value

/** Плавный переход между стилями: все цвета анимируются одновременно. */
@Composable
private fun animateTokens(t: StyleTokens): StyleTokens {
    val radius by animateIntAsState(t.radius, tween(450), label = "radius")
    return t.copy(
        background = anim(t.background),
        blob1 = anim(t.blob1), blob2 = anim(t.blob2), blob3 = anim(t.blob3),
        card = anim(t.card), cardHigh = anim(t.cardHigh), border = anim(t.border),
        text = anim(t.text), muted = anim(t.muted),
        accent = anim(t.accent), accent2 = anim(t.accent2), onAccent = anim(t.onAccent),
        hero1 = anim(t.hero1), hero2 = anim(t.hero2),
        onHero = anim(t.onHero), onHeroMuted = anim(t.onHeroMuted),
        radius = radius,
    )
}

/** Для диалогов и шторок нужны непрозрачные цвета, поэтому «стекло» накладываем на фон. */
private fun colorSchemeFor(t: StyleTokens): ColorScheme {
    val card = t.card.compositeOver(t.background)
    val high = t.cardHigh.compositeOver(t.background)
    val outline = t.muted.copy(alpha = 0.6f)
    return if (t.dark) darkColorScheme(
        primary = t.accent, onPrimary = t.onAccent,
        primaryContainer = high, onPrimaryContainer = t.text,
        secondary = t.accent2, onSecondary = t.onAccent,
        secondaryContainer = high, onSecondaryContainer = t.text,
        tertiary = t.muted, onTertiary = t.background,
        background = t.background, onBackground = t.text,
        surface = t.background, onSurface = t.text,
        surfaceVariant = high, onSurfaceVariant = t.muted,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = t.background, surfaceContainerLow = card,
        surfaceContainer = card, surfaceContainerHigh = high, surfaceContainerHighest = high,
        outline = outline, outlineVariant = t.border.compositeOver(t.background),
        error = Color(0xFFFF6B6B), onError = Color(0xFF000000),
    ) else lightColorScheme(
        primary = t.accent, onPrimary = t.onAccent,
        primaryContainer = high, onPrimaryContainer = t.text,
        secondary = t.accent2, onSecondary = t.onAccent,
        secondaryContainer = high, onSecondaryContainer = t.text,
        tertiary = t.muted, onTertiary = t.background,
        background = t.background, onBackground = t.text,
        surface = t.background, onSurface = t.text,
        surfaceVariant = high, onSurfaceVariant = t.muted,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = t.background, surfaceContainerLow = card,
        surfaceContainer = card, surfaceContainerHigh = high, surfaceContainerHighest = high,
        outline = outline, outlineVariant = t.border.compositeOver(t.background),
        error = Color(0xFFD93636), onError = Color(0xFFFFFFFF),
    )
}

private fun typographyFor(t: StyleTokens): Typography {
    val mono = t.heading == HeadingKind.MONO
    val heavy = t.heading == HeadingKind.HEAVY || t.heading == HeadingKind.HEAVY_ITALIC
    val k = if (mono) 0.86f else 1f
    val head = t.headFamily
    val body = if (mono) FontFamily.Monospace else FontFamily.SansSerif
    val hw = t.headWeight
    val hs = if (t.heading == HeadingKind.HEAVY_ITALIC) FontStyle.Italic else FontStyle.Normal
    val ls = if (heavy) (-0.8).sp else (-0.4).sp

    fun h(size: Int, line: Int, w: FontWeight = hw) = TextStyle(
        fontFamily = head, fontStyle = hs, fontWeight = w,
        fontSize = (size * k).sp, lineHeight = (line * k).sp, letterSpacing = ls,
    )
    fun b(size: Int, line: Int, w: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = TextStyle(
        fontFamily = body, fontWeight = w,
        fontSize = (size * k).sp, lineHeight = (line * k).sp, letterSpacing = spacing.sp,
    )
    return Typography(
        displaySmall = h(34, 40),
        headlineLarge = h(30, 36),
        headlineMedium = h(26, 32),
        headlineSmall = h(22, 28, FontWeight.SemiBold),
        titleLarge = b(20, 26, FontWeight.SemiBold),
        titleMedium = b(16, 22, FontWeight.SemiBold, 0.1),
        bodyLarge = b(16, 24),
        bodyMedium = b(14, 20),
        labelLarge = b(14, 20, FontWeight.Medium),
        labelMedium = b(12, 16, FontWeight.Medium, 0.4),
        labelSmall = b(11, 14, FontWeight.Medium, 1.0),
    )
}

private fun shapesFor(t: StyleTokens): Shapes {
    val r = t.radius.toFloat()
    return Shapes(
        extraSmall = RoundedCornerShape((r * 0.3f).dp),
        small = RoundedCornerShape((r * 0.5f).dp),
        medium = RoundedCornerShape((r * 0.7f).dp),
        large = RoundedCornerShape(r.dp),
        extraLarge = RoundedCornerShape((r * 1.1f).dp),
    )
}

@Composable
fun MyScheduleTheme(
    style: AppStyle,
    dark: Boolean,
    liveBackground: Boolean,
    content: @Composable () -> Unit,
) {
    val target = remember(style, dark) { tokensFor(style, dark) }
    val t = animateTokens(target)
    CompositionLocalProvider(LocalTokens provides t, LocalLiveBackground provides liveBackground) {
        MaterialTheme(
            colorScheme = colorSchemeFor(t),
            typography = typographyFor(t),
            shapes = shapesFor(t),
            content = content,
        )
    }
}
