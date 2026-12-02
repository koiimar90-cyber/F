package com.myschedule.app.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.glance.unit.ColorProvider
import com.myschedule.app.R
import com.myschedule.app.appGraph
import com.myschedule.app.data.AppStyle
import com.myschedule.app.data.Lesson
import com.myschedule.app.data.ThemeMode
import com.myschedule.app.domain.DayState
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.NextDay
import com.myschedule.app.domain.computeDayState
import com.myschedule.app.domain.displayIcon
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.domain.nextLessonDay
import com.myschedule.app.domain.relativeDayLabel
import com.myschedule.app.ui.theme.StyleTokens
import com.myschedule.app.ui.theme.tokensFor
import java.time.LocalDateTime
import kotlin.math.max
import kotlin.math.min

/** Снимок расписания на «сейчас»: из него рисуются все три виджета. */
data class WidgetSnapshot(
    val now: LocalDateTime,
    val dayName: String,
    val dateText: String,
    val lessons: List<Lesson>,
    val state: DayState,
    val nextDay: NextDay?,
    val tokens: StyleTokens,
    val opacity: Float,
) {
    val nowSeconds: Int get() = now.toLocalTime().toSecondOfDay()

    companion object {
        suspend fun load(context: Context): WidgetSnapshot {
            val graph = context.applicationContext.appGraph
            val now = LocalDateTime.now()
            val dow = now.dayOfWeek.value
            val all = graph.repository.getLessons()
            val today = all.filter { it.dayOfWeek == dow }.sortedBy { it.startMinutes }
            val settings = graph.settings.current()
            val dark = when (settings.theme) {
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
                lessons = today,
                state = computeDayState(today, now.toLocalTime().toSecondOfDay()),
                nextDay = nextLessonDay(all, now.toLocalDate()),
                tokens = tokensFor(settings.style, dark),
                opacity = settings.widgetOpacity,
            )
        }
    }
}

/** Цвета текста виджета берутся из текущего стиля приложения. */
class WP(val t: StyleTokens) {
    private val panelColor = if (t.heroIsDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.07f)
    val text = ColorProvider(t.onHero)
    val muted = ColorProvider(t.onHeroMuted)
    val accent = ColorProvider(t.accent)
    val panel = ColorProvider(panelColor)
    val track = ColorProvider(t.onHero.copy(alpha = 0.2f))
    val textInt: Int = t.onHero.toArgb()
}

/**
 * Фон виджета рисуется в Bitmap точно под размер виджета: градиент стиля, свечение, рамка
 * и скруглённые углы. Так внешний вид одинаков на всех версиях Android, а прозрачность
 * задаётся в настройках.
 */
object WidgetBackground {
    fun create(context: Context, wDp: Float, hDp: Float, t: StyleTokens, opacity: Float): Bitmap {
        val density = context.resources.displayMetrics.density
        var scale = density
        val longest = max(wDp, hDp) * density
        if (longest > 720f) scale = density * 720f / longest

        val w = (wDp * scale).toInt().coerceAtLeast(48)
        val h = (hDp * scale).toInt().coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = min(t.radius, 28) * scale
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val wf = w.toFloat()
        val hf = h.toFloat()

        fun Color.withOpacity(extra: Float = 1f): Int = copy(alpha = (alpha * opacity * extra).coerceIn(0f, 1f)).toArgb()

        // Для «стеклянных» стилей подкладываем полупрозрачный фон, чтобы текст читался на любых обоях.
        if (t.glass) {
            paint.color = t.background.withOpacity(0.55f)
            canvas.drawRoundRect(rect, radius, radius, paint)
        }

        paint.shader = LinearGradient(0f, 0f, wf, hf, intArrayOf(t.hero1.withOpacity(), t.hero2.withOpacity()), null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, radius, radius, paint)

        paint.shader = RadialGradient(
            wf * 0.92f, 0f, wf * 0.9f,
            intArrayOf(t.blob1.withOpacity(0.9f), t.blob1.copy(alpha = 0f).toArgb()),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, radius, radius, paint)

        if (t.grid) {
            paint.shader = null
            paint.strokeWidth = 1f
            paint.color = t.accent.copy(alpha = 0.07f * opacity).toArgb()
            val step = 14f * scale
            var x = 0f
            while (x < wf) { canvas.drawLine(x, 0f, x, hf, paint); x += step }
            var y = 0f
            while (y < hf) { canvas.drawLine(0f, y, wf, y, paint); y += step }
        }

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f * scale
        paint.color = (if (t.style == AppStyle.CYBER) t.accent.copy(alpha = 0.55f) else t.border).withOpacity()
        val inset = paint.strokeWidth / 2f
        canvas.drawRoundRect(RectF(inset, inset, wf - inset, hf - inset), radius, radius, paint)
        return bmp
    }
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
    val icon: String,
    val room: String?,
    val timeRange: String?,
    val dayLabel: String?,
    val timerSeconds: Long?,
    val timerCaption: String?,
    val progress: Float?,
    /** Блок «Дальше»: уроки и их номера. */
    val upcoming: List<Pair<Lesson, Int>>,
    /** Короткая строка для малого виджета. */
    val smallNext: String,
)

fun WidgetSnapshot.toModel(): WidgetModel {
    fun range(l: Lesson) = "${fmtTime(l.startMinutes)}–${fmtTime(l.endMinutes)}"
    fun room(l: Lesson): String? = l.room.ifBlank { null }
    fun upFrom(index: Int): List<Pair<Lesson, Int>> =
        lessons.withIndex().filter { it.index >= index }.map { it.value to it.index + 1 }

    return when (val s = state) {
        is DayState.InLesson -> WidgetModel(
            label = "Сейчас · урок ${s.number}",
            title = s.lesson.subject,
            icon = s.lesson.displayIcon(),
            room = room(s.lesson),
            timeRange = range(s.lesson),
            dayLabel = null,
            timerSeconds = s.secondsLeft,
            timerCaption = "до конца урока",
            progress = s.progress,
            upcoming = upFrom(s.number),
            smallNext = s.next?.let { "Далее в ${fmtTime(it.startMinutes)}" } ?: "Последний урок",
        )
        is DayState.InBreak -> WidgetModel(
            label = "Перемена",
            title = "Перемена",
            icon = "☕",
            room = null,
            timeRange = null,
            dayLabel = null,
            timerSeconds = s.secondsLeft,
            timerCaption = "до урока ${s.nextNumber}",
            progress = s.progress,
            upcoming = upFrom(s.nextNumber - 1),
            smallNext = "Далее в ${fmtTime(s.next.startMinutes)}",
        )
        is DayState.BeforeStart -> WidgetModel(
            label = "Скоро начало",
            title = s.first.subject,
            icon = s.first.displayIcon(),
            room = room(s.first),
            timeRange = range(s.first),
            dayLabel = null,
            timerSeconds = s.secondsLeft,
            timerCaption = "до начала занятий",
            progress = null,
            upcoming = upFrom(1),
            smallNext = "Начало в ${fmtTime(s.first.startMinutes)}",
        )
        DayState.Finished, DayState.NoLessons -> {
            val nd = nextDay
            if (nd != null) {
                val f = nd.lessons.first()
                val rel = relativeDayLabel(nd.offset, nd.date)
                WidgetModel(
                    label = "Следующий урок",
                    title = f.subject,
                    icon = f.displayIcon(),
                    room = room(f),
                    timeRange = range(f),
                    dayLabel = rel,
                    timerSeconds = null,
                    timerCaption = null,
                    progress = null,
                    upcoming = nd.lessons.drop(1).mapIndexed { i, l -> l to i + 2 },
                    smallNext = "$rel в ${fmtTime(f.startMinutes)}",
                )
            } else {
                val finished = state is DayState.Finished
                WidgetModel(
                    label = if (finished) "Готово" else dayName,
                    title = when {
                        finished -> "На сегодня всё!"
                        now.dayOfWeek.value == 7 -> "Выходной"
                        else -> "Сегодня нет уроков"
                    },
                    icon = if (finished) "🎉" else "🌴",
                    room = null, timeRange = null, dayLabel = null,
                    timerSeconds = null, timerCaption = null, progress = null,
                    upcoming = emptyList(),
                    smallNext = "Откройте приложение",
                )
            }
        }
    }
}
