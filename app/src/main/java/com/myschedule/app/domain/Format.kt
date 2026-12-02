package com.myschedule.app.domain

import java.time.LocalDate
import java.util.Locale

object Days {
    val full = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
    val short = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private val months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )

    fun dateText(d: LocalDate): String = "${d.dayOfMonth} ${months[d.monthValue - 1]}"
}

fun fmtTime(minutes: Int): String =
    String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)

/** 75 → «01:15», 3725 → «1:02:05» */
fun fmtClock(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec)
    else String.format(Locale.ROOT, "%02d:%02d", m, sec)
}

fun fmtDuration(minutes: Int): String = when {
    minutes < 60 -> "$minutes мин"
    minutes % 60 == 0 -> "${minutes / 60} ч"
    else -> "${minutes / 60} ч ${minutes % 60} мин"
}

fun untilText(seconds: Long): String {
    if (seconds < 60) return "меньше минуты"
    val min = ((seconds + 59) / 60).toInt()
    return "через " + fmtDuration(min)
}

fun greeting(hour: Int): String = when (hour) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

/** 8100 → «2 ч 15 мин» (округление вверх до минуты). */
fun fmtHM(seconds: Long): String = fmtDuration(((seconds.coerceAtLeast(0) + 59) / 60).toInt().coerceAtLeast(1))

fun lessonsWord(n: Int): String = when {
    n % 100 in 11..14 -> "уроков"
    n % 10 == 1 -> "урок"
    n % 10 in 2..4 -> "урока"
    else -> "уроков"
}
