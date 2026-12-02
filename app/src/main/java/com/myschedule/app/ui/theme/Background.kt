package com.myschedule.app.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.myschedule.app.data.AppStyle

/**
 * Фон приложения: мягкие цветные свечения, которые медленно дрейфуют,
 * плюс фирменные детали стиля (сетка у «Кибера», диагональная полоса у «Чернил»).
 */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = AppTheme.tokens
    val live = LocalLiveBackground.current
    val drift: State<Float> = if (live) {
        rememberInfiniteTransition(label = "drift").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
            label = "driftValue",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(t.background)
            .drawBehind {
                val d = drift.value
                val w = size.width
                val h = size.height

                fun glow(color: Color, cx: Float, cy: Float, r: Float) {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(color, color.copy(alpha = 0f)),
                            center = Offset(cx, cy),
                            radius = r,
                        )
                    )
                }
                glow(t.blob1, w * (0.12f + 0.30f * d), h * (0.08f + 0.06f * d), w * 1.05f)
                glow(t.blob2, w * (0.98f - 0.30f * d), h * (0.45f + 0.10f * d), w * 0.95f)
                glow(t.blob3, w * (0.15f + 0.25f * d), h * (0.97f - 0.10f * d), w * 1.05f)

                if (t.grid) {
                    val step = 28.dp.toPx()
                    val line = t.accent.copy(alpha = if (t.dark) 0.05f else 0.07f)
                    var x = 0f
                    while (x < w) { drawLine(line, Offset(x, 0f), Offset(x, h), 1f); x += step }
                    var y = 0f
                    while (y < h) { drawLine(line, Offset(0f, y), Offset(w, y), 1f); y += step }
                }
                if (t.style == AppStyle.INK) {
                    rotate(-18f, pivot = Offset(w / 2f, h / 2f)) {
                        drawRect(
                            t.accent.copy(alpha = if (t.dark) 0.10f else 0.08f),
                            topLeft = Offset(-w * 0.2f, h * 0.58f),
                            size = Size(w * 1.4f, h * 0.09f),
                        )
                    }
                }
            },
        content = content,
    )
}
