@file:OptIn(ExperimentalMaterial3Api::class)

package com.myschedule.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.ui.theme.AppTheme
import com.myschedule.app.ui.theme.buttonShape
import kotlin.math.abs

// ------------------------------------------------------------------ движение

/** Карточка слегка «продавливается» при нажатии. */
fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = 0.97f): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) pressedScale else 1f,
        spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "press",
    )
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Плавное появление элемента списка: проявление + подъём, с каскадной задержкой. */
fun Modifier.appear(index: Int): Modifier = composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        a.animateTo(1f, tween(480, delayMillis = index.coerceIn(0, 8) * 60, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 32.dp.toPx()
    }
}

@Composable
fun rememberHaptics(): () -> Unit {
    val h = LocalHapticFeedback.current
    return remember(h) { { h.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
}

// ------------------------------------------------------------------ поверхности

/** Универсальная карточка: матовая, «стеклянная» или плоская — по текущему стилю. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    high: Boolean = false,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val t = AppTheme.tokens
    val shape = RoundedCornerShape(t.radius.dp)
    val base = if (high) t.cardHigh else t.card
    val fill: Brush =
        if (t.glass) Brush.verticalGradient(listOf(base.copy(alpha = (base.alpha * 1.5f).coerceAtMost(1f)), base))
        else SolidColor(base)
    val border: Brush = when {
        borderColor != null -> SolidColor(borderColor)
        t.glass -> Brush.linearGradient(listOf(t.border, t.border.copy(alpha = t.border.alpha * 0.2f)))
        else -> SolidColor(t.border)
    }
    val source = remember { MutableInteractionSource() }
    val look = modifier
        .pressScale(source)
        .clip(shape)
        .background(fill)
        .border(1.dp, border, shape)
    Column(
        modifier = if (onClick != null) {
            look.clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
        } else look,
        content = content,
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Panel(modifier, onClick, content = content)

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = AppTheme.tokens.text.copy(alpha = 0.10f),
    content: Color = AppTheme.tokens.text,
) {
    Box(modifier.clip(CircleShape).background(container).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = AppTheme.tokens.muted,
        modifier = modifier.padding(start = 4.dp, top = 8.dp),
    )
}

/** Квадратная плитка с эмодзи-иконкой предмета. */
@Composable
fun EmojiTile(emoji: String, size: Dp, tint: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.3f)
    Box(
        modifier.size(size).clip(shape)
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.34f), tint.copy(alpha = 0.12f))))
            .border(1.dp, tint.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = (size.value * 0.5f).sp) }
}

// ------------------------------------------------------------------ кнопки

@Composable
fun PrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = Button(
    onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled,
    shape = buttonShape(), content = content,
)

@Composable
fun SecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = OutlinedButton(
    onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled,
    shape = buttonShape(), border = BorderStroke(1.dp, AppTheme.tokens.border), content = content,
)

// ------------------------------------------------------------------ переключатель дней

/**
 * Пн–Вс. Цветная «таблетка» скользит за пальцем при свайпе страниц ([position] — дробный индекс).
 * Точка под буквой отмечает сегодняшний день.
 */
@Composable
fun DayChips(
    position: Float,
    today: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    days: Int = 7,
) {
    val t = AppTheme.tokens
    val outer = RoundedCornerShape(t.radius.coerceAtMost(24).dp)
    val inner = RoundedCornerShape(t.radius.coerceAtMost(18).dp)
    Box(
        modifier.fillMaxWidth().clip(outer).background(t.card).border(1.dp, t.border, outer).padding(4.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(54.dp)) {
            val gap = 4.dp
            val chipW = (maxWidth - gap * (days - 1)) / days
            Box(
                Modifier.offset(x = (chipW + gap) * position).width(chipW).fillMaxHeight()
                    .clip(inner).background(Brush.horizontalGradient(listOf(t.accent, t.accent2)))
            )
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (i in 0 until days) {
                    val k = (1f - abs(position - i)).coerceIn(0f, 1f)
                    val fg = lerp(t.text, t.onAccent, k)
                    Column(
                        Modifier.width(chipW).fillMaxHeight().clip(inner).clickable { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(Days.short[i], style = MaterialTheme.typography.labelLarge, color = fg)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            Modifier.size(5.dp).clip(CircleShape)
                                .background(if (i == today) lerp(t.accent, t.onAccent, k) else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ таймер и прогресс

/** Таймер, у которого каждая цифра «прокатывается» при смене, как на механическом табло. */
@Composable
fun RollingTimer(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    key(text.length) {
        Row(modifier) {
            text.forEachIndexed { i, ch ->
                if (ch == ':') {
                    Text(":", style = style, color = color.copy(alpha = 0.55f))
                } else {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            (slideInVertically(tween(280)) { -it } + fadeIn(tween(280))) togetherWith
                                (slideOutVertically(tween(280)) { it } + fadeOut(tween(200)))
                        },
                        label = "digit$i",
                    ) { c -> Text(c.toString(), style = style, color = color) }
                }
            }
        }
    }
}

@Composable
fun AnimatedProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    track: Color = AppTheme.tokens.text.copy(alpha = 0.12f),
) {
    val p by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(900, easing = LinearOutSlowInEasing),
        label = "progress",
    )
    val shine = rememberInfiniteTransition(label = "shine").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "shineValue",
    )
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(p).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color)))
                .drawWithContent {
                    drawContent()
                    val band = 90.dp.toPx()
                    val x = (size.width + band) * shine.value - band
                    drawRect(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), Color.Transparent),
                            startX = x, endX = x + band,
                        )
                    )
                }
        )
    }
}

// ------------------------------------------------------------------ поля выбора

@Composable
fun TimeButton(label: String, minutes: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = AppTheme.tokens
    Panel(modifier, onClick = onClick, high = true) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = t.muted)
            Text(fmtTime(minutes), style = MaterialTheme.typography.titleLarge, color = t.text)
        }
    }
}

@Composable
fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val t = AppTheme.tokens
    val ring by animateFloatAsState(if (selected) 1f else 0f, spring(stiffness = 500f), label = "ring")
    Box(
        Modifier.size(38.dp).graphicsLayer { scaleX = 0.9f + 0.1f * ring; scaleY = 0.9f + 0.1f * ring }
            .clip(CircleShape).background(color)
            .border((3 * ring).dp, t.text.copy(alpha = ring), CircleShape)
            .clickable(onClick = onClick)
    )
}

@Composable
fun TimePickDialog(title: String, initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = true)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(24.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(20.dp))
                TimePicker(state = state)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text("Готово") }
                }
            }
        }
    }
}

@Composable
fun StepperRow(
    label: String,
    value: Int,
    unit: String,
    min: Int,
    max: Int,
    step: Int,
    onChange: (Int) -> Unit,
    zeroLabel: String? = null,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FilledTonalIconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, enabled = value > min) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            if (value == 0 && zeroLabel != null) zeroLabel else "$value $unit".trim(),
            Modifier.widthIn(min = 64.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        FilledTonalIconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, enabled = value < max) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun StepperDialog(
    title: String,
    initial: Int,
    min: Int,
    max: Int,
    step: Int,
    unit: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var value by remember { mutableIntStateOf(initial.coerceIn(min, max)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { StepperRow("Длительность", value, unit, min, max, step, { value = it }) },
        confirmButton = { TextButton(onClick = { onConfirm(value) }) { Text("Готово") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
