package com.myschedule.app.domain

import com.myschedule.app.data.BellSlot
import com.myschedule.app.data.Lesson
import java.time.LocalDateTime

/** Что происходит в выбранный день прямо сейчас. */
sealed interface DayState {
    data object NoLessons : DayState
    data class BeforeStart(val first: Lesson, val secondsLeft: Long) : DayState
    data class InLesson(
        val lesson: Lesson,
        val number: Int,
        val secondsLeft: Long,
        val progress: Float,
        val next: Lesson?,
        val nextNumber: Int,
    ) : DayState
    data class InBreak(
        val previous: Lesson?,
        val next: Lesson,
        val nextNumber: Int,
        val secondsLeft: Long,
        val progress: Float,
    ) : DayState
    data object Finished : DayState
}

fun computeDayState(dayLessons: List<Lesson>, nowSeconds: Int): DayState {
    val lessons = dayLessons.sortedWith(compareBy({ it.startMinutes }, { it.id }))
    if (lessons.isEmpty()) return DayState.NoLessons

    for ((i, l) in lessons.withIndex()) {
        val s = l.startMinutes * 60
        val e = l.endMinutes * 60
        if (nowSeconds in s until e) {
            val total = (e - s).coerceAtLeast(1)
            return DayState.InLesson(
                lesson = l,
                number = i + 1,
                secondsLeft = (e - nowSeconds).toLong(),
                progress = ((nowSeconds - s).toFloat() / total).coerceIn(0f, 1f),
                next = lessons.getOrNull(i + 1),
                nextNumber = i + 2,
            )
        }
    }

    val nextIdx = lessons.indexOfFirst { it.startMinutes * 60 > nowSeconds }
    if (nextIdx == -1) return DayState.Finished
    val next = lessons[nextIdx]
    if (nextIdx == 0) return DayState.BeforeStart(next, (next.startMinutes * 60 - nowSeconds).toLong())

    val prev = lessons[nextIdx - 1]
    val from = prev.endMinutes * 60
    val to = next.startMinutes * 60
    return DayState.InBreak(
        previous = prev,
        next = next,
        nextNumber = nextIdx + 1,
        secondsLeft = (to - nowSeconds).toLong(),
        progress = ((nowSeconds - from).toFloat() / (to - from).coerceAtLeast(1)).coerceIn(0f, 1f),
    )
}

enum class EventType { BEFORE, START, END }

data class ScheduleEvent(
    val time: LocalDateTime,
    val type: EventType,
    val lesson: Lesson,
    val number: Int,
    val next: Lesson?,
)

/** Ближайшее событие (за N минут до урока / начало / конец) строго после [after] в пределах недели. */
fun nextEvent(
    all: List<Lesson>,
    after: LocalDateTime,
    types: Set<EventType>,
    leadMinutes: Int,
): ScheduleEvent? {
    val byDay = all.groupBy { it.dayOfWeek }
    for (offset in 0..8) {
        val date = after.toLocalDate().plusDays(offset.toLong())
        val lessons = byDay[date.dayOfWeek.value]?.sortedBy { it.startMinutes } ?: continue
        val midnight = date.atStartOfDay()
        var best: ScheduleEvent? = null
        lessons.forEachIndexed { i, l ->
            val next = lessons.getOrNull(i + 1)
            fun consider(type: EventType, minute: Int) {
                if (type !in types) return
                val time = midnight.plusMinutes(minute.toLong())
                val b = best
                if (time.isAfter(after) && (b == null || time.isBefore(b.time))) {
                    best = ScheduleEvent(time, type, l, i + 1, next)
                }
            }
            consider(EventType.BEFORE, l.startMinutes - leadMinutes)
            consider(EventType.START, l.startMinutes)
            consider(EventType.END, l.endMinutes)
        }
        if (best != null) return best
    }
    return null
}

/** Генератор расписания звонков: старт, длина урока, перемена, количество, большая перемена. */
fun generateBells(
    startMinutes: Int,
    lessonMinutes: Int,
    breakMinutes: Int,
    count: Int,
    bigBreakAfter: Int,
    bigBreakMinutes: Int,
): List<BellSlot> {
    var t = startMinutes
    return (1..count).map { n ->
        val s = t
        val e = s + lessonMinutes
        t = e + if (n == bigBreakAfter) bigBreakMinutes else breakMinutes
        BellSlot(n, s.coerceIn(0, 1438), e.coerceIn(1, 1439))
    }
}

/** Ближайший учебный день после [from] (завтра, послезавтра …) вместе с его уроками. */
data class NextDay(val offset: Int, val date: java.time.LocalDate, val lessons: List<Lesson>)

fun nextLessonDay(all: List<Lesson>, from: java.time.LocalDate): NextDay? {
    for (offset in 1..7) {
        val date = from.plusDays(offset.toLong())
        val lessons = all.filter { it.dayOfWeek == date.dayOfWeek.value }.sortedBy { it.startMinutes }
        if (lessons.isNotEmpty()) return NextDay(offset, date, lessons)
    }
    return null
}

fun relativeDayLabel(offset: Int, date: java.time.LocalDate): String = when (offset) {
    0 -> "Сегодня"
    1 -> "Завтра"
    2 -> "Послезавтра"
    else -> Days.full[date.dayOfWeek.value - 1]
}
