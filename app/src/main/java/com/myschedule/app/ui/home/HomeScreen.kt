package com.myschedule.app.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.Lesson
import com.myschedule.app.domain.DayState
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.NextDay
import com.myschedule.app.domain.computeDayState
import com.myschedule.app.domain.displayIcon
import com.myschedule.app.domain.fmtClock
import com.myschedule.app.domain.fmtHM
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.domain.greeting
import com.myschedule.app.domain.lessonsWord
import com.myschedule.app.domain.nextLessonDay
import com.myschedule.app.domain.relativeDayLabel
import com.myschedule.app.domain.untilText
import com.myschedule.app.ui.AnimatedProgressBar
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.DayChips
import com.myschedule.app.ui.EmojiTile
import com.myschedule.app.ui.Panel
import com.myschedule.app.ui.Pill
import com.myschedule.app.ui.PrimaryButton
import com.myschedule.app.ui.RollingTimer
import com.myschedule.app.ui.SectionTitle
import com.myschedule.app.ui.appear
import com.myschedule.app.ui.rememberHaptics
import com.myschedule.app.ui.theme.AppTheme
import com.myschedule.app.ui.theme.headText
import com.myschedule.app.ui.theme.timerTextStyle
import kotlinx.coroutines.launch
import java.time.LocalDate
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
    val nowState = vm.now.collectAsStateWithLifecycle()
    val todayIdx by remember { derivedStateOf { nowState.value.dayOfWeek.value - 1 } }
    val todayDate by remember { derivedStateOf { nowState.value.toLocalDate() } }

    val pager = rememberPagerState(initialPage = todayIdx) { 7 }
    val scope = rememberCoroutineScope()
    val haptic = rememberHaptics()
    val bottom = padding.calculateBottomPadding()

    Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
        Header(
            nowState = nowState,
            showToday = pager.currentPage != todayIdx,
            onToday = { scope.launch { pager.animateScrollToPage(todayIdx) } },
        )
        Spacer(Modifier.height(14.dp))
        DayChips(
            position = pager.currentPage + pager.currentPageOffsetFraction,
            today = todayIdx,
            onSelect = { haptic(); scope.launch { pager.animateScrollToPage(it) } },
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            beyondViewportPageCount = 1,
        ) { page ->
            if (page == todayIdx) TodayPage(nowState, lessons, bottom, onOpenSchedule)
            else PreviewPage(page, todayIdx, todayDate, lessons, bottom)
        }
    }
}

// ------------------------------------------------------------------ шапка

@Composable
private fun Header(nowState: State<LocalDateTime>, showToday: Boolean, onToday: () -> Unit) {
    val t = AppTheme.tokens
    val hour by remember { derivedStateOf { nowState.value.hour } }
    val date by remember { derivedStateOf { nowState.value.toLocalDate() } }

    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${greeting(hour)} · ${Days.dateText(date)}",
                style = MaterialTheme.typography.labelLarge, color = t.muted,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                headText(Days.full[date.dayOfWeek.value - 1]),
                style = MaterialTheme.typography.displaySmall, color = t.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedVisibility(visible = showToday, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
            Pill("Сегодня", Modifier.clickable(onClick = onToday), container = t.accent, content = t.onAccent)
        }
    }
}

// ------------------------------------------------------------------ сегодня

@Composable
private fun TodayPage(
    nowState: State<LocalDateTime>,
    lessons: List<Lesson>,
    bottom: Dp,
    onOpenSchedule: () -> Unit,
) {
    val now = nowState.value
    val today = now.toLocalDate()
    val dow = now.dayOfWeek.value
    val dayLessons = remember(lessons, dow) { lessons.filter { it.dayOfWeek == dow }.sortedBy { it.startMinutes } }
    val nowSec = now.toLocalTime().toSecondOfDay()
    val state = remember(dayLessons, nowSec) { computeDayState(dayLessons, nowSec) }
    val nextDay = remember(lessons, today) { nextLessonDay(lessons, today) }
    val total = dayLessons.size

    fun restText(n: Int) = if (n <= 0) "последний" else "$n ${lessonsWord(n)}"
    fun untilEnd() = "через " + fmtHM(dayLessons.last().endMinutes * 60L - nowSec)

    val stats: List<Pair<String, String>>? = when (state) {
        is DayState.InLesson -> listOf(
            "Урок" to "${state.number} из $total",
            "Осталось" to restText(total - state.number),
            "Конец дня" to untilEnd(),
        )
        is DayState.InBreak -> listOf(
            "Дальше" to "урок ${state.nextNumber}",
            "Осталось" to restText(total - state.nextNumber + 1),
            "Конец дня" to untilEnd(),
        )
        is DayState.BeforeStart -> listOf(
            "Уроков" to "$total",
            "Начало" to fmtTime(dayLessons.first().startMinutes),
            "Конец" to fmtTime(dayLessons.last().endMinutes),
        )
        else -> null
    }
    val next: Pair<Lesson, Int>? = when (state) {
        is DayState.InLesson -> state.next?.let { it to state.nextNumber }
        is DayState.InBreak -> state.next to state.nextNumber
        is DayState.BeforeStart -> state.first to 1
        else -> null
    }
    val showNextDay = (state is DayState.Finished || state is DayState.NoLessons) && nextDay != null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bottom + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hero") {
            AnimatedContent(
                targetState = state,
                contentKey = { it::class },
                transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(220)) },
                label = "hero",
            ) { s -> Hero(s, onOpenSchedule) }
        }
        stats?.let { st ->
            item(key = "stats") {
                Row(Modifier.fillMaxWidth().appear(1), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    st.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
                }
            }
        }
        next?.let { (lesson, number) ->
            item(key = "next") { NextLessonCard(lesson, number, lesson.startMinutes * 60L - nowSec, Modifier.appear(2)) }
        }
        if (showNextDay && nextDay != null) {
            item(key = "nextday") { NextDayCard(nextDay, Modifier.appear(1)) }
        }
        if (dayLessons.isNotEmpty()) {
            item(key = "title") { SectionTitle("Сегодня · $total ${lessonsWord(total)}") }
            itemsIndexed(dayLessons, key = { _, l -> "l${l.id}" }) { i, l ->
                LessonRow(i + 1, l, statusOf(l, nowSec), Modifier.appear(i + 3))
            }
        }
    }
}

// ------------------------------------------------------------------ другие дни

@Composable
private fun PreviewPage(page: Int, todayIdx: Int, todayDate: LocalDate, lessons: List<Lesson>, bottom: Dp) {
    val t = AppTheme.tokens
    val dayLessons = remember(lessons, page) { lessons.filter { it.dayOfWeek == page + 1 }.sortedBy { it.startMinutes } }
    val offset = page - todayIdx
    val date = todayDate.plusDays(offset.toLong())
    val rel = when (offset) { 1 -> "Завтра"; 2 -> "Послезавтра"; -1 -> "Вчера"; else -> "" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = bottom + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "summary") {
            Panel(Modifier.fillMaxWidth().appear(0)) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(headText(Days.full[page]), style = MaterialTheme.typography.headlineMedium, color = t.text)
                            Text(
                                listOf(rel, Days.dateText(date)).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.titleMedium, color = t.muted,
                            )
                        }
                        if (dayLessons.isNotEmpty()) Pill("${dayLessons.size} ${lessonsWord(dayLessons.size)}")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            dayLessons.isNotEmpty() ->
                                "Занятия ${fmtTime(dayLessons.first().startMinutes)}–${fmtTime(dayLessons.last().endMinutes)}"
                            page == 6 -> "Выходной — можно отдыхать"
                            else -> "В этот день уроков нет"
                        },
                        style = MaterialTheme.typography.bodyLarge, color = t.muted,
                    )
                }
            }
        }
        itemsIndexed(dayLessons, key = { _, l -> "p${l.id}" }) { i, l ->
            LessonRow(i + 1, l, null, Modifier.appear(i + 1))
        }
    }
}

// ------------------------------------------------------------------ главная карточка

@Composable
private fun HeroCard(glow: Color, content: @Composable ColumnScope.() -> Unit) {
    val t = AppTheme.tokens
    val shape = RoundedCornerShape((t.radius + 6).dp)
    val breathe = rememberInfiniteTransition(label = "breathe").animateFloat(
        initialValue = 0.7f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200), RepeatMode.Reverse),
        label = "breatheValue",
    )
    val border = if (t.glass) Brush.linearGradient(listOf(t.border, t.border.copy(alpha = t.border.alpha * 0.2f)))
    else SolidColor(t.border)

    Box(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(t.hero1, t.hero2)))
            .drawBehind {
                val k = breathe.value
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = 0.34f * k), glow.copy(alpha = 0f)),
                        center = Offset(size.width * 0.92f, 0f),
                        radius = size.width * 0.95f,
                    )
                )
                if (t.grid) { // уголки в стиле «Кибер»
                    val len = 16.dp.toPx()
                    val m = 10.dp.toPx()
                    val c = t.accent
                    val w = 2f
                    fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                        drawLine(c, Offset(x, y), Offset(x + dx * len, y), w)
                        drawLine(c, Offset(x, y), Offset(x, y + dy * len), w)
                    }
                    corner(m, m, 1f, 1f)
                    corner(size.width - m, m, -1f, 1f)
                    corner(m, size.height - m, 1f, -1f)
                    corner(size.width - m, size.height - m, -1f, -1f)
                }
            }
            .border(1.dp, border, shape)
            .padding(24.dp)
    ) { Column(content = content) }
}

@Composable
private fun LiveBadge() {
    val t = AppTheme.tokens
    val pulse = rememberInfiniteTransition(label = "live").animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse",
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).graphicsLayer { alpha = pulse.value }.clip(CircleShape).background(t.accent))
        Spacer(Modifier.width(6.dp))
        Text("СЕЙЧАС", style = MaterialTheme.typography.labelSmall, color = t.onHeroMuted)
    }
}

@Composable
private fun HeroPill(text: String) {
    val t = AppTheme.tokens
    Pill(text, container = t.onHero.copy(alpha = 0.14f), content = t.onHero)
}

@Composable
private fun Hero(state: DayState, onOpenSchedule: () -> Unit) {
    val t = AppTheme.tokens
    val type = MaterialTheme.typography
    when (state) {
        is DayState.InLesson -> {
            val l = state.lesson
            val glow = Color(l.color)
            HeroCard(glow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroPill("Урок ${state.number}")
                    if (l.room.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        HeroPill("Каб. ${l.room}")
                    }
                    Spacer(Modifier.weight(1f))
                    LiveBadge()
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiTile(l.displayIcon(), 60.dp, glow)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(headText(l.subject), style = type.displaySmall, color = t.onHero, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${fmtTime(l.startMinutes)} – ${fmtTime(l.endMinutes)}",
                            style = type.titleMedium, color = t.onHeroMuted,
                        )
                    }
                }
                if (l.note.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text("📌 ${l.note}", style = type.bodyMedium, color = t.onHeroMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(22.dp))
                RollingTimer(fmtClock(state.secondsLeft), timerTextStyle(), t.onHero)
                Text("до конца урока", style = type.bodyMedium, color = t.onHeroMuted)
                Spacer(Modifier.height(16.dp))
                AnimatedProgressBar(state.progress, t.accent, track = t.onHero.copy(alpha = 0.16f))
                Spacer(Modifier.height(8.dp))
                Row {
                    Text("${(state.progress * 100).toInt()}%", style = type.labelMedium, color = t.onHeroMuted)
                    Spacer(Modifier.weight(1f))
                    Text("осталось ${fmtHM(state.secondsLeft)}", style = type.labelMedium, color = t.onHeroMuted)
                }
            }
        }

        is DayState.InBreak -> HeroCard(t.accent) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeroPill("Перемена")
                Spacer(Modifier.weight(1f))
                LiveBadge()
            }
            Spacer(Modifier.height(20.dp))
            Text(headText("До урока ${state.nextNumber}"), style = type.displaySmall, color = t.onHero)
            Text(state.next.subject, style = type.titleMedium, color = t.onHeroMuted)
            Spacer(Modifier.height(22.dp))
            RollingTimer(fmtClock(state.secondsLeft), timerTextStyle(), t.onHero)
            Text("до начала следующего урока", style = type.bodyMedium, color = t.onHeroMuted)
            Spacer(Modifier.height(16.dp))
            AnimatedProgressBar(state.progress, t.accent, track = t.onHero.copy(alpha = 0.16f))
        }

        is DayState.BeforeStart -> HeroCard(t.accent) {
            HeroPill("Занятия ещё не начались")
            Spacer(Modifier.height(20.dp))
            Text(headText("Скоро в школу"), style = type.displaySmall, color = t.onHero)
            Text("Первый урок в ${fmtTime(state.first.startMinutes)}", style = type.titleMedium, color = t.onHeroMuted)
            Spacer(Modifier.height(22.dp))
            RollingTimer(fmtClock(state.secondsLeft), timerTextStyle(), t.onHero)
            Text("до начала занятий", style = type.bodyMedium, color = t.onHeroMuted)
        }

        DayState.Finished -> HeroCard(t.accent) {
            Text("🎉", fontSize = 40.sp)
            Spacer(Modifier.height(8.dp))
            Text(headText("На сегодня всё!"), style = type.displaySmall, color = t.onHero)
            Spacer(Modifier.height(6.dp))
            Text("Уроки закончились — можно отдыхать.", style = type.bodyLarge, color = t.onHeroMuted)
        }

        DayState.NoLessons -> HeroCard(t.accent) {
            Text("🌴", fontSize = 40.sp)
            Spacer(Modifier.height(8.dp))
            Text(headText("Уроков нет"), style = type.displaySmall, color = t.onHero)
            Spacer(Modifier.height(6.dp))
            Text("На сегодня в расписании ничего не запланировано.", style = type.bodyLarge, color = t.onHeroMuted)
            Spacer(Modifier.height(18.dp))
            PrimaryButton(onClick = onOpenSchedule) { Text("Открыть расписание") }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    val t = AppTheme.tokens
    Panel(modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = t.muted, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NextLessonCard(lesson: Lesson, number: Int, secondsUntil: Long, modifier: Modifier = Modifier) {
    val t = AppTheme.tokens
    val c = Color(lesson.color)
    Panel(modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(lesson.displayIcon(), 48.dp, c)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("СЛЕДУЮЩИЙ УРОК · $number", style = MaterialTheme.typography.labelSmall, color = t.muted)
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(fmtTime(lesson.startMinutes), style = MaterialTheme.typography.titleLarge, color = t.text)
                Text(untilText(secondsUntil), style = MaterialTheme.typography.labelMedium, color = t.muted)
            }
        }
    }
}

/** «Следующий урок · Завтра» со списком «Дальше» — как в виджете из референса. */
@Composable
private fun NextDayCard(nd: NextDay, modifier: Modifier = Modifier) {
    val t = AppTheme.tokens
    val type = MaterialTheme.typography
    val first = nd.lessons.first()
    val c = Color(first.color)
    Box(modifier) {
        HeroCard(c) {
            Text("СЛЕДУЮЩИЙ УРОК", style = type.labelSmall, color = t.onHeroMuted)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiTile(first.displayIcon(), 52.dp, c)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(headText(first.subject), style = type.headlineSmall, color = t.onHero, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (first.room.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        HeroPill("каб. ${first.room}")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("${fmtTime(first.startMinutes)} – ${fmtTime(first.endMinutes)}", style = type.headlineMedium, color = t.onHero)
            Text(relativeDayLabel(nd.offset, nd.date), style = type.titleMedium, color = t.accent)

            val rest = nd.lessons.drop(1).take(3)
            if (rest.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(t.onHero.copy(alpha = 0.08f)).padding(14.dp)
                ) {
                    Text("ДАЛЬШЕ", style = type.labelSmall, color = t.onHeroMuted)
                    rest.forEach { l ->
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(l.displayIcon(), fontSize = 20.sp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(l.subject, style = type.titleMedium, color = t.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    listOfNotNull(fmtTime(l.startMinutes), l.room.takeIf { it.isNotBlank() }?.let { "каб. $it" })
                                        .joinToString(" · "),
                                    style = type.bodyMedium, color = t.onHeroMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ строка урока

@Composable
private fun LessonRow(number: Int, lesson: Lesson, status: LessonStatus?, modifier: Modifier = Modifier) {
    val t = AppTheme.tokens
    val c = Color(lesson.color)
    val live = status == LessonStatus.NOW
    val info = listOfNotNull(
        "${fmtTime(lesson.startMinutes)}–${fmtTime(lesson.endMinutes)}",
        lesson.room.takeIf { it.isNotBlank() }?.let { "каб. $it" },
    ).joinToString(" · ")

    Panel(
        modifier = modifier.fillMaxWidth().alpha(if (status == LessonStatus.DONE) 0.5f else 1f),
        high = live,
        borderColor = if (live) c.copy(alpha = 0.8f) else null,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(lesson.displayIcon(), 44.dp, c)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(info, style = MaterialTheme.typography.bodyMedium, color = t.muted)
                if (lesson.note.isNotBlank()) {
                    Text("📌 ${lesson.note}", style = MaterialTheme.typography.labelMedium, color = t.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            when (status) {
                LessonStatus.DONE -> Icon(Icons.Rounded.Check, contentDescription = null, tint = t.muted)
                LessonStatus.NOW -> Pill("Идёт", container = c.copy(alpha = 0.22f), content = c)
                else -> Text("$number", style = MaterialTheme.typography.titleMedium, color = t.muted)
            }
        }
    }
}
