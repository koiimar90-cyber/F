package com.myschedule.app.widget

import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.glance.unit.ColorProvider
import com.myschedule.app.R
import com.myschedule.app.appGraph
import com.myschedule.app.data.Lesson
import com.myschedule.app.data.ThemeMode
import com.myschedule.app.domain.DayState
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.computeDayState
import com.myschedule.app.domain.fmtTime
import java.time.LocalDateTime

/** Снимок расписания на «сейчас»: из него рисуются все три виджета. */
data class WidgetSnapshot(
    val now: LocalDateTime,
    val dayName: String,
    val dateText: String,
    val lessons: List<Lesson>,
    val state: DayState,
    val dark: Boolean,
) {
    val nowSeconds: Int get() = now.toLocalTime().toSecondOfDay()

    companion object {
        suspend fun load(context: Context): WidgetSnapshot {
            val graph = context.applicationContext.appGraph
            val now = LocalDateTime.now()
            val dow = now.dayOfWeek.value
            val lessons = graph.repository.getLessons()
                .filter { it.dayOfWeek == dow }
                .sortedBy { it.startMinutes }
            val dark = when (graph.settings.current().theme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM ->
                    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                        Configuration.UI_MODE_NIGHT_YES
            }
            return WidgetSnapshot(
                now = now,
                dayName = Days.full[dow - 1],
                dateText = Days.dateText(now.toLocalDate()),
                lessons = lessons,
                state = computeDayState(lessons, now.toLocalTime().toSecondOfDay()),
                dark = dark,
            )
        }
    }
}

/** Палитра виджетов: графит/белый, полупрозрачный фон. */
class WidgetPalette(dark: Boolean) {
    private val bgColor = if (dark) Color(0xE60A0A0B) else Color(0xEBF6F6F8)
    private val cardColor = if (dark) Color(0xFF1B1B1E) else Color(0xFFFFFFFF)
    private val primaryColor = if (dark) Color(0xFFFFFFFF) else Color(0xFF0B0B0C)
    private val secondaryColor = if (dark) Color(0xFF9B9BA3) else Color(0xFF6B6B72)
    private val trackColor = if (dark) Color(0xFF2E2E32) else Color(0xFFD9D9DE)

    val background = ColorProvider(bgColor)
    val card = ColorProvider(cardColor)
    val primary = ColorProvider(primaryColor)
    val secondary = ColorProvider(secondaryColor)
    val track = ColorProvider(trackColor)
    val primaryInt: Int = primaryColor.toArgb()
    val primaryRaw: Color = primaryColor
}

/** Живой обратный отсчёт: системный Chronometer тикает сам, без обновлений виджета. */
object TimerViews {
    fun build(context: Context, remainingSeconds: Long, color: Int, sizeSp: Float): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_timer).apply {
            setChronometerCountDown(R.id.widget_timer, true)
            setChronometer(
                R.id.widget_timer,
                SystemClock.elapsedRealtime() + remainingSeconds.coerceAtLeast(0) * 1000L,
                null,
                true,
            )
            setTextColor(R.id.widget_timer, color)
            setTextViewTextSize(R.id.widget_timer, TypedValue.COMPLEX_UNIT_SP, sizeSp)
        }
}

/** Всё, что нужно показать в виджете, независимо от его размера. */
data class WidgetModel(
    val label: String,
    val title: String,
    val detail: String?,
    val timerSeconds: Long?,
    val timerCaption: String?,
    val progress: Float?,
    val next: Lesson?,
    val nextNumber: Int?,
    val nextLine: String,
    val smallNext: String?,
    val accent: Color?,
)

private fun range(l: Lesson): String {
    val room = if (l.room.isBlank()) "" else " · каб. ${l.room}"
    return "${fmtTime(l.startMinutes)}–${fmtTime(l.endMinutes)}$room"
}

fun WidgetSnapshot.toModel(): WidgetModel = when (val s = state) {
    is DayState.InLesson -> WidgetModel(
        label = "Урок №${s.number}",
        title = s.lesson.subject,
        detail = range(s.lesson),
        timerSeconds = s.secondsLeft,
        timerCaption = "до конца урока",
        progress = s.progress,
        next = s.next,
        nextNumber = s.nextNumber,
        nextLine = s.next?.let { "Далее: ${it.subject} · ${fmtTime(it.startMinutes)}" } ?: "Последний урок",
        smallNext = s.next?.let { "Следующий в ${fmtTime(it.startMinutes)}" } ?: "Последний урок",
        accent = Color(s.lesson.color),
    )
    is DayState.InBreak -> WidgetModel(
        label = "Перемена",
        title = "Перемена",
        detail = "До урока №${s.nextNumber}",
        timerSeconds = s.secondsLeft,
        timerCaption = "до начала урока",
        progress = s.progress,
        next = s.next,
        nextNumber = s.nextNumber,
        nextLine = "Далее: ${s.next.subject} · ${fmtTime(s.next.startMinutes)}",
        smallNext = "Следующий в ${fmtTime(s.next.startMinutes)}",
        accent = null,
    )
    is DayState.BeforeStart -> WidgetModel(
        label = "Скоро начало",
        title = s.first.subject,
        detail = "Первый урок · ${range(s.first)}",
        timerSeconds = s.secondsLeft,
        timerCaption = "до начала занятий",
        progress = null,
        next = s.first,
        nextNumber = 1,
        nextLine = "Первый урок в ${fmtTime(s.first.startMinutes)}",
        smallNext = "Начало в ${fmtTime(s.first.startMinutes)}",
        accent = Color(s.first.color),
    )
    DayState.Finished -> WidgetModel(
        label = "Готово",
        title = "На сегодня всё!",
        detail = "Уроки закончились",
        timerSeconds = null, timerCaption = null, progress = null,
        next = null, nextNumber = null,
        nextLine = "Хорошего отдыха", smallNext = "Хорошего отдыха",
        accent = null,
    )
    DayState.NoLessons -> WidgetModel(
        label = dayName,
        title = if (now.dayOfWeek.value == 7) "Выходной" else "Сегодня нет уроков",
        detail = null,
        timerSeconds = null, timerCaption = null, progress = null,
        next = null, nextNumber = null,
        nextLine = "Добавьте уроки в приложении", smallNext = "Откройте приложение",
        accent = null,
    )
}
