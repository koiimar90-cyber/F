package com.myschedule.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.myschedule.app.data.AppStyle

enum class HeadingKind { NORMAL, MONO, HEAVY, HEAVY_ITALIC }

/**
 * Все цвета и параметры одного стиля (светлого или тёмного варианта).
 * Это чистые данные без Compose-состояния — их используют и экраны, и виджеты.
 */
@Immutable
data class StyleTokens(
    val style: AppStyle,
    val dark: Boolean,
    val background: Color,
    val blob1: Color,
    val blob2: Color,
    val blob3: Color,
    val card: Color,
    val cardHigh: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val hero1: Color,
    val hero2: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val radius: Int,
    val glass: Boolean,
    val heading: HeadingKind,
    val grid: Boolean,
) {
    val heroIsDark: Boolean get() = onHero.luminance() > 0.5f
    val headFamily: FontFamily get() = if (heading == HeadingKind.MONO) FontFamily.Monospace else FontFamily.SansSerif
    val headWeight: FontWeight
        get() = when (heading) {
            HeadingKind.HEAVY, HeadingKind.HEAVY_ITALIC -> FontWeight.Black
            else -> FontWeight.Bold
        }
    val upperHeadings: Boolean get() = heading == HeadingKind.MONO || heading == HeadingKind.HEAVY_ITALIC
}

private fun c(rgb: Int, a: Float = 1f): Color = Color((0xFF shl 24) or rgb).copy(alpha = a)

fun styleTitle(s: AppStyle): String = when (s) {
    AppStyle.GRAPHITE -> "Графит"
    AppStyle.GLASS -> "Жидкое стекло"
    AppStyle.HOLO -> "Голограмма"
    AppStyle.CYBER -> "Кибер"
    AppStyle.INK -> "Чернила"
    AppStyle.GOLD -> "Золото"
}

fun styleSubtitle(s: AppStyle): String = when (s) {
    AppStyle.GRAPHITE -> "Чёрный минимализм"
    AppStyle.GLASS -> "Матовое стекло"
    AppStyle.HOLO -> "Y2K и перламутр"
    AppStyle.CYBER -> "Чёрный и лайм"
    AppStyle.INK -> "Фиолетовый, жирный шрифт"
    AppStyle.GOLD -> "Тёплая бронза"
}

fun tokensFor(style: AppStyle, dark: Boolean): StyleTokens = when (style) {

    AppStyle.GRAPHITE -> if (dark) StyleTokens(
        style, true,
        background = c(0x000000), blob1 = c(0xFFFFFF, 0.08f), blob2 = c(0x8E8E93, 0.06f), blob3 = c(0xFFFFFF, 0.04f),
        card = c(0x141416), cardHigh = c(0x1C1C1F), border = c(0x2A2A2E),
        text = c(0xF5F5F7), muted = c(0x9B9BA3), accent = c(0xFFFFFF), accent2 = c(0xC7C7CC), onAccent = c(0x000000),
        hero1 = c(0x26262C), hero2 = c(0x111113), onHero = c(0xF5F5F7), onHeroMuted = c(0x9B9BA3),
        radius = 28, glass = false, heading = HeadingKind.NORMAL, grid = false,
    ) else StyleTokens(
        style, false,
        background = c(0xF4F4F6), blob1 = c(0x000000, 0.05f), blob2 = c(0x6B6B72, 0.06f), blob3 = c(0x000000, 0.03f),
        card = c(0xFFFFFF), cardHigh = c(0xF1F1F4), border = c(0xE0E0E5),
        text = c(0x0B0B0C), muted = c(0x6B6B72), accent = c(0x0B0B0C), accent2 = c(0x3A3A3F), onAccent = c(0xFFFFFF),
        hero1 = c(0xFFFFFF), hero2 = c(0xECECF0), onHero = c(0x0B0B0C), onHeroMuted = c(0x6B6B72),
        radius = 28, glass = false, heading = HeadingKind.NORMAL, grid = false,
    )

    AppStyle.GLASS -> if (dark) StyleTokens(
        style, true,
        background = c(0x0A1220), blob1 = c(0x7C5CFF, 0.55f), blob2 = c(0x22D3EE, 0.40f), blob3 = c(0xFF8A5C, 0.30f),
        card = c(0xFFFFFF, 0.07f), cardHigh = c(0xFFFFFF, 0.11f), border = c(0xFFFFFF, 0.22f),
        text = c(0xF1F5F9), muted = c(0xA7B4C8), accent = c(0x7DD3FC), accent2 = c(0xA5B4FC), onAccent = c(0x06121F),
        hero1 = c(0xFFFFFF, 0.18f), hero2 = c(0xFFFFFF, 0.06f), onHero = c(0xF1F5F9), onHeroMuted = c(0xB6C3D6),
        radius = 32, glass = true, heading = HeadingKind.NORMAL, grid = false,
    ) else StyleTokens(
        style, false,
        background = c(0xE6ECF4), blob1 = c(0xFFB36B, 0.60f), blob2 = c(0x8E7BFF, 0.45f), blob3 = c(0x5EE3D3, 0.50f),
        card = c(0xFFFFFF, 0.55f), cardHigh = c(0xFFFFFF, 0.72f), border = c(0xFFFFFF, 0.95f),
        text = c(0x0E1726), muted = c(0x56657A), accent = c(0x2F6BFF), accent2 = c(0x22D3EE), onAccent = c(0xFFFFFF),
        hero1 = c(0xFFFFFF, 0.78f), hero2 = c(0xFFFFFF, 0.38f), onHero = c(0x0E1726), onHeroMuted = c(0x56657A),
        radius = 32, glass = true, heading = HeadingKind.NORMAL, grid = false,
    )

    AppStyle.HOLO -> if (dark) StyleTokens(
        style, true,
        background = c(0x06050E), blob1 = c(0x8B5CF6, 0.55f), blob2 = c(0x22D3EE, 0.35f), blob3 = c(0xF472B6, 0.40f),
        card = c(0xFFFFFF, 0.06f), cardHigh = c(0xFFFFFF, 0.10f), border = c(0xFFFFFF, 0.20f),
        text = c(0xF5F2FF), muted = c(0xA9A3C7), accent = c(0xC4B5FD), accent2 = c(0x7DD3FC), onAccent = c(0x0A0716),
        hero1 = c(0x8B5CF6, 0.50f), hero2 = c(0x22D3EE, 0.22f), onHero = c(0xFFFFFF), onHeroMuted = c(0xD0C8F0),
        radius = 28, glass = true, heading = HeadingKind.HEAVY, grid = false,
    ) else StyleTokens(
        style, false,
        background = c(0xE9E9E4), blob1 = c(0xC4B5FD, 0.85f), blob2 = c(0xF9A8D4, 0.65f), blob3 = c(0x93C5FD, 0.65f),
        card = c(0xFFFFFF, 0.65f), cardHigh = c(0xFFFFFF, 0.82f), border = c(0x121212, 0.12f),
        text = c(0x121212), muted = c(0x5E5E66), accent = c(0x6D4AFF), accent2 = c(0xC084FC), onAccent = c(0xFFFFFF),
        hero1 = c(0xC4B5FD, 0.85f), hero2 = c(0x93C5FD, 0.55f), onHero = c(0x121212), onHeroMuted = c(0x4A4A58),
        radius = 28, glass = true, heading = HeadingKind.HEAVY, grid = false,
    )

    AppStyle.CYBER -> if (dark) StyleTokens(
        style, true,
        background = c(0x0B0B0B), blob1 = c(0xC6FF00, 0.12f), blob2 = c(0xC6FF00, 0.05f), blob3 = c(0xC6FF00, 0.06f),
        card = c(0x111111), cardHigh = c(0x171717), border = c(0x2E2E2E),
        text = c(0xEDEDED), muted = c(0x8C8C8C), accent = c(0xC6FF00), accent2 = c(0x9BD100), onAccent = c(0x000000),
        hero1 = c(0x161616), hero2 = c(0x0D0D0D), onHero = c(0xEDEDED), onHeroMuted = c(0x8C8C8C),
        radius = 2, glass = false, heading = HeadingKind.MONO, grid = true,
    ) else StyleTokens(
        style, false,
        background = c(0xECECE4), blob1 = c(0xC6FF00, 0.30f), blob2 = c(0xC6FF00, 0.14f), blob3 = c(0xC6FF00, 0.16f),
        card = c(0xFFFFFF), cardHigh = c(0xF6F6F0), border = c(0x0B0B0B, 0.20f),
        text = c(0x0B0B0B), muted = c(0x5A5A52), accent = c(0x0B0B0B), accent2 = c(0x5E7A00), onAccent = c(0xC6FF00),
        hero1 = c(0xFFFFFF), hero2 = c(0xE4E4DA), onHero = c(0x0B0B0B), onHeroMuted = c(0x5A5A52),
        radius = 2, glass = false, heading = HeadingKind.MONO, grid = true,
    )

    AppStyle.INK -> if (dark) StyleTokens(
        style, true,
        background = c(0x07050A), blob1 = c(0x9B30FF, 0.45f), blob2 = c(0x6D28D9, 0.25f), blob3 = c(0x9B30FF, 0.12f),
        card = c(0x100C16), cardHigh = c(0x171021), border = c(0x2E2440),
        text = c(0xF3EFF8), muted = c(0x9D91B0), accent = c(0xA24BFF), accent2 = c(0xD1A3FF), onAccent = c(0xFFFFFF),
        hero1 = c(0x2D1250), hero2 = c(0x0F0A16), onHero = c(0xF3EFF8), onHeroMuted = c(0xB7A8CC),
        radius = 8, glass = false, heading = HeadingKind.HEAVY_ITALIC, grid = false,
    ) else StyleTokens(
        style, false,
        background = c(0xEBE7F0), blob1 = c(0xA24BFF, 0.30f), blob2 = c(0x6D28D9, 0.14f), blob3 = c(0xA24BFF, 0.12f),
        card = c(0xFFFFFF), cardHigh = c(0xF6F2FA), border = c(0x1A1124, 0.14f),
        text = c(0x120C1A), muted = c(0x6A5C7C), accent = c(0x7B1FE0), accent2 = c(0xB070FF), onAccent = c(0xFFFFFF),
        hero1 = c(0xE6D3FF), hero2 = c(0xFFFFFF), onHero = c(0x120C1A), onHeroMuted = c(0x6A5C7C),
        radius = 8, glass = false, heading = HeadingKind.HEAVY_ITALIC, grid = false,
    )

    AppStyle.GOLD -> if (dark) StyleTokens(
        style, true,
        background = c(0x0E0904), blob1 = c(0xF5A524, 0.35f), blob2 = c(0xC2701F, 0.25f), blob3 = c(0xFFD27A, 0.12f),
        card = c(0x1B140B), cardHigh = c(0x241A0E), border = c(0x3A2B17),
        text = c(0xFFF3DC), muted = c(0xC7AE85), accent = c(0xF6C560), accent2 = c(0xFFE0A3), onAccent = c(0x2A1A05),
        hero1 = c(0xB87A2E), hero2 = c(0x6B4220), onHero = c(0xFFF6E6), onHeroMuted = c(0xF0D9B0),
        radius = 30, glass = false, heading = HeadingKind.NORMAL, grid = false,
    ) else StyleTokens(
        style, false,
        background = c(0xF7F0E4), blob1 = c(0xF5A524, 0.35f), blob2 = c(0xC2701F, 0.20f), blob3 = c(0xFFD27A, 0.30f),
        card = c(0xFFFFFF), cardHigh = c(0xFFF9EE), border = c(0x2A1A05, 0.12f),
        text = c(0x2A1A05), muted = c(0x7A6240), accent = c(0x9A5F18), accent2 = c(0xD49A3A), onAccent = c(0xFFFFFF),
        hero1 = c(0xD79A3A), hero2 = c(0xA8671F), onHero = c(0xFFFFFF), onHeroMuted = c(0xFFF0D6),
        radius = 30, glass = false, heading = HeadingKind.NORMAL, grid = false,
    )
}
