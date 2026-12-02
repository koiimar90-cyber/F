package com.myschedule.app.data

import android.content.Context
import com.myschedule.app.system.Scheduler
import com.myschedule.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow

/**
 * Единая точка изменения расписания. После любой записи пересчитываются
 * уведомления и обновляются виджеты — так приложение, виджеты и будильники всегда синхронны.
 */
class ScheduleRepository(
    private val context: Context,
    private val dao: ScheduleDao,
    @Suppress("unused") private val settings: SettingsStore,
) {
    val lessons: Flow<List<Lesson>> = dao.observeLessons()
    val bells: Flow<List<BellSlot>> = dao.observeBells()

    suspend fun getLessons(): List<Lesson> = dao.getLessons()
    suspend fun getBells(): List<BellSlot> = dao.getBells()

    suspend fun ensureDefaults() {
        if (dao.getBells().isEmpty()) dao.insertBells(DefaultBells.list)
    }

    // ---------- Уроки ----------

    suspend fun saveLesson(lesson: Lesson) {
        if (lesson.id == 0L) dao.insert(lesson) else dao.update(lesson)
        changed()
    }

    suspend fun restoreLesson(lesson: Lesson) { dao.insert(lesson); changed() }
    suspend fun deleteLesson(lesson: Lesson) { dao.delete(lesson); changed() }

    /** Перестановка: предметы меняются местами, время слотов остаётся — день всегда хронологичен. */
    suspend fun swapContent(a: Lesson, b: Lesson) {
        dao.updateAll(
            listOf(
                a.copy(subject = b.subject, room = b.room, color = b.color, icon = b.icon, note = b.note),
                b.copy(subject = a.subject, room = a.room, color = a.color, icon = a.icon, note = a.note),
            )
        )
        changed()
    }

    /** Меняет перемену после урока [index]; все следующие уроки сдвигаются. false — не влезает в сутки. */
    suspend fun setBreakAfter(day: List<Lesson>, index: Int, minutes: Int): Boolean {
        val cur = day.getOrNull(index) ?: return false
        val nxt = day.getOrNull(index + 1) ?: return false
        val delta = (cur.endMinutes + minutes) - nxt.startMinutes
        val shifted = day.drop(index + 1).map {
            it.copy(startMinutes = it.startMinutes + delta, endMinutes = it.endMinutes + delta)
        }
        if (shifted.any { it.startMinutes < 0 || it.endMinutes > 1439 }) return false
        dao.updateAll(shifted)
        changed()
        return true
    }

    suspend fun clearDay(day: Int) { dao.clearDay(day); changed() }

    suspend fun copyDay(from: Int, to: Int) {
        val src = dao.getLessons().filter { it.dayOfWeek == from }
        dao.replaceDay(to, src.map { it.copy(id = 0, dayOfWeek = to) })
        changed()
    }

    // ---------- Звонки ----------

    suspend fun saveBell(slot: BellSlot) { dao.insertBells(listOf(slot)); changed() }

    suspend fun replaceBells(list: List<BellSlot>) { dao.replaceBells(list); changed() }

    suspend fun deleteBell(number: Int) {
        val rest = dao.getBells().filter { it.number != number }.sortedBy { it.number }
            .mapIndexed { i, b -> b.copy(number = i + 1) }
        dao.replaceBells(rest)
        changed()
    }

    suspend fun setBellBreakAfter(index: Int, minutes: Int): Boolean {
        val bells = dao.getBells().sortedBy { it.number }
        val cur = bells.getOrNull(index) ?: return false
        val nxt = bells.getOrNull(index + 1) ?: return false
        val delta = (cur.endMinutes + minutes) - nxt.startMinutes
        val shifted = bells.drop(index + 1).map {
            it.copy(startMinutes = it.startMinutes + delta, endMinutes = it.endMinutes + delta)
        }
        if (shifted.any { it.startMinutes < 0 || it.endMinutes > 1439 }) return false
        dao.insertBells(shifted)
        changed()
        return true
    }

    /** Проставляет время звонков всем урокам: N-й урок дня получает время N-го звонка. */
    suspend fun applyBellsToAllDays(): Int {
        val bells = dao.getBells().sortedBy { it.number }
        val updated = dao.getLessons().groupBy { it.dayOfWeek }.flatMap { (_, list) ->
            list.sortedBy { it.startMinutes }.mapIndexedNotNull { i, l ->
                bells.getOrNull(i)?.let { b -> l.copy(startMinutes = b.startMinutes, endMinutes = b.endMinutes) }
            }
        }
        dao.updateAll(updated)
        changed()
        return updated.size
    }

    // ---------- Резервная копия и пример ----------

    suspend fun exportJson(): String = BackupManager.toJson(dao.getLessons(), dao.getBells())

    /** Возвращает число восстановленных уроков или null, если файл некорректен. */
    suspend fun importJson(json: String): Int? {
        val parsed = runCatching { BackupManager.parse(json) }.getOrNull() ?: return null
        dao.replaceAll(parsed.lessons, parsed.bells.ifEmpty { DefaultBells.list })
        changed()
        return parsed.lessons.size
    }

    suspend fun loadSample() {
        val bells = dao.getBells().ifEmpty { DefaultBells.list }.sortedBy { it.number }
        val plan: Map<Int, List<Pair<String, String>>> = mapOf(
            1 to listOf("Математика" to "204", "Русский язык" to "112", "Физика" to "301", "История" to "215", "Английский язык" to "118", "Физкультура" to "Зал"),
            2 to listOf("Литература" to "112", "Алгебра" to "204", "Биология" to "305", "Химия" to "306", "География" to "210", "Информатика" to "401"),
            3 to listOf("Геометрия" to "204", "Английский язык" to "118", "Физика" to "301", "Русский язык" to "112", "Обществознание" to "215", "Музыка" to "101"),
            4 to listOf("Алгебра" to "204", "Литература" to "112", "Химия" to "306", "Физкультура" to "Зал", "История" to "215", "Информатика" to "401"),
            5 to listOf("Геометрия" to "204", "Биология" to "305", "Английский язык" to "118", "Физика" to "301", "География" to "210"),
            6 to listOf("Математика" to "204", "Русский язык" to "112", "Информатика" to "401", "Классный час" to "112"),
        )
        val lessons = plan.flatMap { (day, items) ->
            items.mapIndexedNotNull { i, (subject, room) ->
                bells.getOrNull(i)?.let {
                    Lesson(dayOfWeek = day, subject = subject, room = room, startMinutes = it.startMinutes,
                        endMinutes = it.endMinutes, color = SubjectColors.forSubject(subject))
                }
            }
        }
        dao.replaceAll(lessons, bells)
        changed()
    }

    private suspend fun changed() {
        Scheduler.rescheduleAll(context)
        WidgetUpdater.updateAll(context)
    }
}
