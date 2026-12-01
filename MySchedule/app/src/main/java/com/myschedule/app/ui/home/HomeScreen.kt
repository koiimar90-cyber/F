package com.myschedule.app.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.Lesson
import com.myschedule.app.domain.DayState
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.computeDayState
import com.myschedule.app.domain.fmtClock
import com.myschedule.app.domain.fmtDuration
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.domain.greeting
import com.myschedule.app.domain.untilText
import com.myschedule.app.ui.AnimatedProgressBar
import com.myschedule.app.ui.AppCard
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.DayChips
import com.myschedule.app.ui.Pill
import com.myschedule.app.ui.SectionTitle
import com.myschedule.app.ui.theme.TimerTextStyle
import java.time.LocalDateTime

private enum class LessonStatus { DONE, NOW, UPCOMING }

private fun statusOf(l: Lesson, nowSec: Int) = when {
    l.endMinutes * 60 <= nowSec -> LessonStatus.DONE
    l.startMinutes * 60 <= nowSec -> LessonStatus.NOW
    else -> LessonStatus.UPCOMING
}

@Composable
fun HomeScreen(vm: AppViewModel, padding: PaddingValues, onOpenSchedule: () -> Unit) {
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    var picked by rememberSaveable { mutableStateOf<Int?>(null) }

    val todayIdx = now.dayOfWeek.value - 1          // 0..6, 6 = воскресенье
    val dayIdx = picked ?: todayIdx
    val isToday = dayIdx == todayIdx
    val dayLessons = remember(lessons, dayIdx) {
        lessons.filter { it.dayOfWeek == dayIdx + 1 }.sortedBy { it.startMinutes }
    }
    val nowSec = now.toLocalTime().toSecondOfDay()
    val state = remember(dayLessons, nowSec) { computeDayState(dayLessons, nowSec) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp, end = 20.dp,
            top = padding.calculateTopPadding() + 16.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") { Header(now) }
        item(key = "days") {
            DayChips(selected = dayIdx, today = todayIdx, onSelect = { picked = if (it == todayIdx) null else it })
        }

        if (isToday) {
            item(key = "hero") {
                AnimatedContent(
                    targetState = state,
                    contentKey = { it::class },
                    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
                    label = "hero",
                ) { s -> Hero(s, onOpenSchedule) }
            }

            val next: Pair<Lesson, Int>? = when (state) {
                is DayState.InLesson -> state.next?.let { it to state.nextNumber }
                is DayState.InBreak -> state.next to state.nextNumber
                is DayState.BeforeStart -> state.first to 1
                else -> null
            }
            next?.let { (lesson, number) ->
                item(key = "next") { NextLessonCard(lesson, number, lesson.startMinutes * 60L - nowSec) }
            }

            if (dayLessons.isNotEmpty()) {
                item(key = "today-title") { SectionTitle("Сегодня · ${dayLessons.size} ${lessonsWord(dayLessons.size)}") }
                itemsIndexed(dayLessons, key = { _, l -> "l${l.id}" }) { i, l ->
                    LessonRow(i + 1, l, statusOf(l, nowSec))
                }
            }
        } else {
            item(key = "summary") {
                val text = if (dayLessons.isEmpty()) "В этот день уроков нет"
                else "${dayLessons.size} ${lessonsWord(dayLessons.size)} · ${fmtTime(dayLessons.first().startMinutes)}–${fmtTime(dayLessons.last().endMinutes)}"
                Text(
                    "${Days.full[dayIdx]} · $text",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(dayLessons, key = { _, l -> "p${l.id}" }) { i, l -> LessonRow(i + 1, l, null) }
        }
    }
}

private fun lessonsWord(n: Int): String = when {
    n % 100 in 11..14 -> "уроков"
    n % 10 == 1 -> "урок"
    n % 10 in 2..4 -> "урока"
    else -> "уроков"
}

@Composable
private fun Header(now: LocalDateTime) {
    val cs = MaterialTheme.colorScheme
    Column {
        Text(greeting(now.hour), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Days.full[now.dayOfWeek.value - 1], style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.width(12.dp))
            Text(
                Days.dateText(now.toLocalDate()),
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
}

/** Большая карточка с мягким цветным свечением в углу. */
@Composable
private fun HeroCard(accent: Color, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(32.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerHigh)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.92f, 0f),
                        radius = size.width * 0.95f,
                    )
                )
            }
            .border(1.dp, cs.outlineVariant, shape)
            .padding(24.dp)
    ) { Column(content = content) }
}

@Composable
private fun LiveBadge(color: Color) {
    val pulse by rememberInfiniteTransition(label = "live").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).alpha(pulse).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text("СЕЙЧАС", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Hero(state: DayState, onOpenSchedule: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    when (state) {
        is DayState.InLesson -> {
            val l = state.lesson
            val c = Color(l.color)
            HeroCard(c) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill("Урок ${state.number}")
                    if (l.room.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Pill("Каб. ${l.room}")
                    }
                    Spacer(Modifier.weight(1f))
                    LiveBadge(c)
                }
                Spacer(Modifier.height(22.dp))
                Text(l.subject, style = MaterialTheme.typography.displaySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${fmtTime(l.startMinutes)} – ${fmtTime(l.endMinutes)}",
                    style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.height(24.dp))
                Text(fmtClock(state.secondsLeft), style = TimerTextStyle)
                Text("до конца урока", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                AnimatedProgressBar(state.progress, c)
                Spacer(Modifier.height(8.dp))
                Row {
                    Text("${(state.progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "осталось ${fmtDuration(((state.secondsLeft + 59) / 60).toInt().coerceAtLeast(1))}",
                        style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        is DayState.InBreak -> HeroCard(cs.onSurfaceVariant) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("Перемена")
                Spacer(Modifier.weight(1f))
                LiveBadge(cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(22.dp))
            Text("До урока ${state.nextNumber}", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(state.next.subject, style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Text(fmtClock(state.secondsLeft), style = TimerTextStyle)
            Text("до начала следующего урока", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            AnimatedProgressBar(state.progress, cs.onSurface)
        }

        is DayState.BeforeStart -> HeroCard(cs.onSurfaceVariant) {
            Pill("Занятия ещё не начались")
            Spacer(Modifier.height(22.dp))
            Text("Скоро в школу", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Первый урок в ${fmtTime(state.first.startMinutes)}",
                style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Text(fmtClock(state.secondsLeft), style = TimerTextStyle)
            Text("до начала занятий", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }

        DayState.Finished -> HeroCard(cs.onSurfaceVariant) {
            Text("На сегодня всё!", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text("Уроки закончились — можно отдыхать.", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
        }

        DayState.NoLessons -> HeroCard(cs.onSurfaceVariant) {
            Text("Уроков нет", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "На сегодня в расписании ничего не запланировано.",
                style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onOpenSchedule) { Text("Открыть расписание") }
        }
    }
}

@Composable
private fun NextLessonCard(lesson: Lesson, number: Int, secondsUntil: Long) {
    val cs = MaterialTheme.colorScheme
    val c = Color(lesson.color)
    AppCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) { Text("$number", color = c, style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("СЛЕДУЮЩИЙ УРОК", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(fmtTime(lesson.startMinutes), style = MaterialTheme.typography.titleLarge)
                Text(untilText(secondsUntil), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LessonRow(number: Int, lesson: Lesson, status: LessonStatus?) {
    val cs = MaterialTheme.colorScheme
    val c = Color(lesson.color)
    val container = if (status == LessonStatus.NOW) cs.surfaceContainerHighest else cs.surfaceContainerHigh
    val border = if (status == LessonStatus.NOW) c.copy(alpha = 0.7f) else cs.outlineVariant
    val info = listOfNotNull(
        "${fmtTime(lesson.startMinutes)}–${fmtTime(lesson.endMinutes)}",
        lesson.room.takeIf { it.isNotBlank() }?.let { "каб. $it" },
    ).joinToString(" · ")

    Surface(
        modifier = Modifier.fillMaxWidth().alpha(if (status == LessonStatus.DONE) 0.45f else 1f),
        shape = RoundedCornerShape(20.dp),
        color = container,
        border = BorderStroke(1.dp, border),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(34.dp).clip(CircleShape).background(c))
            Spacer(Modifier.width(14.dp))
            Text("$number", style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(22.dp))
            Column(Modifier.weight(1f)) {
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(info, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            when (status) {
                LessonStatus.DONE -> Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.onSurfaceVariant)
                LessonStatus.NOW -> Pill("Идёт", container = c.copy(alpha = 0.2f), content = c)
                else -> {}
            }
        }
    }
}
