package com.myschedule.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myschedule.app.App
import com.myschedule.app.data.AppSettings
import com.myschedule.app.data.AppStyle
import com.myschedule.app.data.BellSlot
import com.myschedule.app.data.Lesson
import com.myschedule.app.data.ThemeMode
import com.myschedule.app.domain.generateBells
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

data class EditorTarget(val lesson: Lesson?, val day: Int)
data class UiMessage(val text: String, val actionLabel: String? = null, val onAction: (() -> Unit)? = null)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val graph = (app as App).graph
    private val repo = graph.repository
    private val store = graph.settings

    val lessons: StateFlow<List<Lesson>> = repo.lessons.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val bells: StateFlow<List<BellSlot>> = repo.bells.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val settings: StateFlow<AppSettings> = store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** «Живые» часы: тикают ровно на границе каждой секунды, пока приложение на экране. */
    val now: StateFlow<LocalDateTime> = flow {
        while (true) {
            val n = LocalDateTime.now()
            emit(n)
            delay(1000L - n.nano / 1_000_000L)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDateTime.now())

    /** Выбранный день на вкладке «Расписание»: 0 = Пн … 5 = Сб. */
    val scheduleDay = MutableStateFlow((LocalDate.now().dayOfWeek.value - 1).let { if (it > 5) 0 else it })
    val editor = MutableStateFlow<EditorTarget?>(null)

    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()
    private fun say(text: String, label: String? = null, action: (() -> Unit)? = null) {
        messageChannel.trySend(UiMessage(text, label, action))
    }

    // ---------- редактор ----------
    fun selectDay(i: Int) { scheduleDay.value = i }
    fun openEditor(lesson: Lesson?) { editor.value = EditorTarget(lesson, scheduleDay.value) }
    fun closeEditor() { editor.value = null }

    // ---------- уроки ----------
    fun saveLesson(l: Lesson) = viewModelScope.launch { repo.saveLesson(l) }

    fun deleteLesson(l: Lesson) = viewModelScope.launch {
        repo.deleteLesson(l)
        say("Урок «${l.subject}» удалён", "Отменить") { viewModelScope.launch { repo.restoreLesson(l) } }
    }

    fun moveLesson(day: List<Lesson>, index: Int, direction: Int) = viewModelScope.launch {
        val a = day.getOrNull(index) ?: return@launch
        val b = day.getOrNull(index + direction) ?: return@launch
        repo.swapContent(a, b)
    }

    fun setBreak(day: List<Lesson>, index: Int, minutes: Int) = viewModelScope.launch {
        if (!repo.setBreakAfter(day, index, minutes)) say("Перемена не помещается в сутки")
    }

    fun clearDay(dayIndex: Int) = viewModelScope.launch {
        repo.clearDay(dayIndex + 1)
        say("День очищен")
    }

    fun copyDay(fromIndex: Int, toIndex: Int) = viewModelScope.launch {
        repo.copyDay(fromIndex + 1, toIndex + 1)
        say("Расписание скопировано")
    }

    // ---------- звонки ----------
    fun saveBell(slot: BellSlot) = viewModelScope.launch { repo.saveBell(slot) }
    fun deleteBell(number: Int) = viewModelScope.launch { repo.deleteBell(number) }

    fun setBellBreak(index: Int, minutes: Int) = viewModelScope.launch {
        if (!repo.setBellBreakAfter(index, minutes)) say("Перемена не помещается в сутки")
    }

    fun createBellSchedule(start: Int, lessonMin: Int, breakMin: Int, count: Int, bigAfter: Int, bigMin: Int) =
        viewModelScope.launch {
            repo.replaceBells(generateBells(start, lessonMin, breakMin, count, bigAfter, bigMin))
            say("Расписание звонков создано")
        }

    fun applyBells() = viewModelScope.launch {
        val n = repo.applyBellsToAllDays()
        say(if (n == 0) "Нет уроков для обновления" else "Время обновлено у уроков: $n")
    }

    // ---------- настройки ----------
    fun setTheme(m: ThemeMode) = viewModelScope.launch { store.setTheme(m); com.myschedule.app.widget.WidgetUpdater.updateAll(getApplication()) }
    fun setStyle(s: AppStyle) = viewModelScope.launch { store.setStyle(s); com.myschedule.app.widget.WidgetUpdater.updateAll(getApplication()) }
    fun setAnimatedBackground(v: Boolean) = viewModelScope.launch { store.setAnimatedBackground(v) }
    fun setWidgetOpacity(v: Float) = viewModelScope.launch { store.setWidgetOpacity(v); com.myschedule.app.widget.WidgetUpdater.updateAll(getApplication()) }
    fun setNotificationsEnabled(v: Boolean) = viewModelScope.launch { store.setNotificationsEnabled(v); reschedule() }
    fun setNotifyBefore(v: Boolean) = viewModelScope.launch { store.setNotifyBefore(v); reschedule() }
    fun setNotifyStart(v: Boolean) = viewModelScope.launch { store.setNotifyStart(v); reschedule() }
    fun setNotifyEnd(v: Boolean) = viewModelScope.launch { store.setNotifyEnd(v); reschedule() }

    private suspend fun reschedule() {
        com.myschedule.app.system.Scheduler.rescheduleAll(getApplication())
        com.myschedule.app.widget.WidgetUpdater.updateAll(getApplication())
    }

    // ---------- данные ----------
    fun exportBackup(uri: Uri) = viewModelScope.launch {
        val ok = runCatching {
            val json = repo.exportJson()
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }.isSuccess
        say(if (ok) "Копия расписания сохранена" else "Не удалось сохранить копию")
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        val text = runCatching {
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)!!.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
            }
        }.getOrNull()
        val count = text?.let { repo.importJson(it) }
        say(if (count == null) "Файл не похож на копию My Schedule" else "Восстановлено уроков: $count")
    }

    fun loadSample() = viewModelScope.launch {
        repo.loadSample()
        say("Пример расписания загружен")
    }
}
