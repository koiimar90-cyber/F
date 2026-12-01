package com.myschedule.app.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.myschedule.app.appGraph
import com.myschedule.app.data.AppSettings
import com.myschedule.app.data.Lesson
import com.myschedule.app.domain.DayState
import com.myschedule.app.domain.EventType
import com.myschedule.app.domain.ScheduleEvent
import com.myschedule.app.domain.computeDayState
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.domain.nextEvent
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Два независимых будильника:
 *  • NOTIFY — ближайшее уведомление (за 5 минут / начало / конец урока);
 *  • TICK   — обновление виджетов на границах уроков и раз в 5 (30) минут.
 * Живой отсчёт в виджетах делает Chronometer, поэтому частые обновления не нужны.
 */
object Scheduler {
    const val ACTION_NOTIFY = "com.myschedule.app.NOTIFY"
    const val ACTION_TICK = "com.myschedule.app.TICK"
    const val EXTRA_TITLE = "title"
    const val EXTRA_TEXT = "text"
    const val EXTRA_TYPE = "type"
    const val EXTRA_TRIGGER = "trigger"

    private const val REQ_NOTIFY = 1001
    private const val REQ_TICK = 1002
    private const val LEAD_MINUTES = 5

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    suspend fun rescheduleAll(context: Context, after: LocalDateTime? = null) {
        val ctx = context.applicationContext
        val graph = ctx.appGraph
        val lessons = graph.repository.getLessons()
        val settings = graph.settings.current()
        val now = LocalDateTime.now()
        val from = if (after != null && after.isAfter(now)) after else now
        scheduleNotification(ctx, lessons, settings, from)
        scheduleTick(ctx, lessons, now)
    }

    private fun intent(ctx: Context, action: String) =
        Intent(ctx, AlarmReceiver::class.java).setAction(action)

    private fun pending(ctx: Context, request: Int, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(ctx, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun millis(t: LocalDateTime): Long = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun scheduleNotification(ctx: Context, lessons: List<Lesson>, s: AppSettings, from: LocalDateTime) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val base = intent(ctx, ACTION_NOTIFY)

        val types = buildSet {
            if (s.notifyBefore) add(EventType.BEFORE)
            if (s.notifyStart) add(EventType.START)
            if (s.notifyEnd) add(EventType.END)
        }
        val event = if (!s.notificationsEnabled || types.isEmpty()) null else nextEvent(lessons, from, types, LEAD_MINUTES)
        if (event == null) {
            am.cancel(pending(ctx, REQ_NOTIFY, base))
            return
        }
        val (title, text) = texts(event)
        val at = millis(event.time)
        base.putExtra(EXTRA_TITLE, title)
            .putExtra(EXTRA_TEXT, text)
            .putExtra(EXTRA_TYPE, event.type.ordinal + 1)
            .putExtra(EXTRA_TRIGGER, at)
        setAlarm(ctx, am, at, pending(ctx, REQ_NOTIFY, base), exact = true)
    }

    private fun scheduleTick(ctx: Context, lessons: List<Lesson>, now: LocalDateTime) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, REQ_TICK, intent(ctx, ACTION_TICK))

        val today = lessons.filter { it.dayOfWeek == now.dayOfWeek.value }
        val state = computeDayState(today, now.toLocalTime().toSecondOfDay())
        val interval = if (state is DayState.InLesson || state is DayState.InBreak) 5L else 30L
        val periodic = now.plusMinutes(interval)
        val boundary = nextEvent(lessons, now, setOf(EventType.START, EventType.END), 0)?.time?.plusSeconds(1)

        val target: LocalDateTime
        val exact: Boolean
        if (boundary != null && boundary.isBefore(periodic)) {
            target = boundary
            exact = true
        } else {
            target = periodic
            exact = false
        }
        setAlarm(ctx, am, millis(target), pi, exact)
    }

    private fun setAlarm(ctx: Context, am: AlarmManager, atMillis: Long, pi: PendingIntent, exact: Boolean) {
        try {
            if (exact && canScheduleExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    private fun texts(e: ScheduleEvent): Pair<String, String> {
        val l = e.lesson
        val room = if (l.room.isBlank()) "" else " · каб. ${l.room}"
        return when (e.type) {
            EventType.BEFORE ->
                "Через $LEAD_MINUTES минут: ${l.subject}" to
                    "Урок №${e.number} · ${fmtTime(l.startMinutes)}–${fmtTime(l.endMinutes)}$room"
            EventType.START ->
                "Урок начался: ${l.subject}" to "№${e.number} · до ${fmtTime(l.endMinutes)}$room"
            EventType.END -> {
                val n = e.next
                if (n != null) {
                    val nr = if (n.room.isBlank()) "" else " · каб. ${n.room}"
                    "Перемена" to "Далее: ${n.subject} в ${fmtTime(n.startMinutes)}$nr"
                } else {
                    "На сегодня всё!" to "Это был последний урок"
                }
            }
        }
    }
}
