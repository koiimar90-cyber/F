package com.myschedule.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Один урок конкретного дня. dayOfWeek: 1 = Пн … 6 = Сб. Время — минуты от полуночи. */
@Entity(tableName = "lessons")
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val subject: String,
    val room: String = "",
    val startMinutes: Int,
    val endMinutes: Int,
    val color: Int,
    /** Эмодзи-иконка предмета; пусто = подбирается автоматически по названию. */
    val icon: String = "",
    /** Короткая заметка / домашнее задание. */
    val note: String = "",
)

/** Слот расписания звонков: номер урока → время начала и конца. */
@Entity(tableName = "bells")
data class BellSlot(
    @PrimaryKey val number: Int,
    val startMinutes: Int,
    val endMinutes: Int,
)

object DefaultBells {
    val list: List<BellSlot> = listOf(
        510 to 555, 565 to 610, 620 to 665, 680 to 725,
        740 to 785, 795 to 840, 850 to 895, 905 to 950,
    ).mapIndexed { i, (s, e) -> BellSlot(i + 1, s, e) }
}

object SubjectColors {
    val palette: List<Int> = listOf(
        0xFFFF6B6B, 0xFFFF9F43, 0xFFFECA57, 0xFF1DD1A1,
        0xFF48DBFB, 0xFF54A0FF, 0xFF7C83FF, 0xFFA29BFE,
        0xFFFF78C4, 0xFFC8A27A, 0xFF8BC34A, 0xFF9AA5B1,
    ).map { it.toInt() }

    fun forSubject(subject: String): Int =
        palette[Math.floorMod(subject.trim().lowercase().hashCode(), palette.size)]
}
