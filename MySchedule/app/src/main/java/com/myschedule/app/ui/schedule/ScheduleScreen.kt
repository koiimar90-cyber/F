@file:OptIn(ExperimentalMaterial3Api::class)

package com.myschedule.app.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.BellSlot
import com.myschedule.app.data.Lesson
import com.myschedule.app.data.SubjectColors
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.fmtDuration
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.ColorDot
import com.myschedule.app.ui.DayChips
import com.myschedule.app.ui.EditorTarget
import com.myschedule.app.ui.StepperDialog
import com.myschedule.app.ui.TimeButton
import com.myschedule.app.ui.TimePickDialog
import com.myschedule.app.ui.ConfirmDialog
import java.time.LocalDate

private val SubjectSuggestions = listOf(
    "Математика", "Алгебра", "Геометрия", "Русский язык", "Литература", "Английский язык",
    "Физика", "Химия", "Биология", "География", "История", "Обществознание",
    "Информатика", "Физкультура", "Музыка", "ИЗО", "Технология", "Классный час",
)

@Composable
fun ScheduleScreen(vm: AppViewModel, padding: PaddingValues) {
    val cs = MaterialTheme.colorScheme
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val bells by vm.bells.collectAsStateWithLifecycle()
    val day by vm.scheduleDay.collectAsStateWithLifecycle()
    val editor by vm.editor.collectAsStateWithLifecycle()
    val todayIdx = remember { LocalDate.now().dayOfWeek.value - 1 }

    val dayLessons = remember(lessons, day) {
        lessons.filter { it.dayOfWeek == day + 1 }.sortedBy { it.startMinutes }
    }

    var menuOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var copyDialog by remember { mutableStateOf(false) }
    var breakIndex by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp, end = 20.dp,
            top = padding.calculateTopPadding() + 16.dp,
            bottom = padding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "title") {
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Расписание", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "Меню") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Копировать из другого дня") }, onClick = { menuOpen = false; copyDialog = true })
                        DropdownMenuItem(
                            text = { Text("Очистить день") },
                            enabled = dayLessons.isNotEmpty(),
                            onClick = { menuOpen = false; confirmClear = true },
                        )
                    }
                }
            }
        }
        item(key = "days") {
            DayChips(selected = day, today = todayIdx, onSelect = vm::selectDay, modifier = Modifier.padding(bottom = 14.dp))
        }
        item(key = "summary") {
            val text = if (dayLessons.isEmpty()) "Уроков нет"
            else "${dayLessons.size} · ${fmtTime(dayLessons.first().startMinutes)}–${fmtTime(dayLessons.last().endMinutes)}"
            Text(
                "${Days.full[day]} · $text",
                style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        if (dayLessons.isEmpty()) {
            item(key = "empty") {
                Surface(
                    shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outlineVariant), modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Здесь пока пусто", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Добавьте первый урок кнопкой «Урок» или скопируйте расписание другого дня.",
                            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.openEditor(null) }) { Text("Добавить урок") }
                            OutlinedButton(onClick = { copyDialog = true }) { Text("Копировать") }
                        }
                    }
                }
            }
        }

        itemsIndexed(dayLessons, key = { _, l -> l.id }) { i, l ->
            Column {
                LessonCard(
                    number = i + 1, lesson = l,
                    canUp = i > 0, canDown = i < dayLessons.lastIndex,
                    onEdit = { vm.openEditor(l) },
                    onUp = { vm.moveLesson(dayLessons, i, -1) },
                    onDown = { vm.moveLesson(dayLessons, i, +1) },
                    onDelete = { vm.deleteLesson(l) },
                )
                val next = dayLessons.getOrNull(i + 1)
                if (next != null) {
                    BreakRow(gap = next.startMinutes - l.endMinutes) { breakIndex = i }
                } else {
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    // ---------- диалоги ----------
    breakIndex?.let { i ->
        val a = dayLessons.getOrNull(i)
        val b = dayLessons.getOrNull(i + 1)
        if (a != null && b != null) {
            StepperDialog(
                title = "Перемена после урока ${i + 1}",
                initial = (b.startMinutes - a.endMinutes).coerceAtLeast(0),
                min = 0, max = 90, step = 5, unit = "мин",
                onDismiss = { breakIndex = null },
                onConfirm = { vm.setBreak(dayLessons, i, it); breakIndex = null },
            )
        } else {
            breakIndex = null
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Очистить ${Days.full[day].lowercase()}?",
            text = "Все уроки этого дня будут удалены.",
            confirmLabel = "Очистить",
            onDismiss = { confirmClear = false },
            onConfirm = { vm.clearDay(day); confirmClear = false },
        )
    }

    if (copyDialog) {
        var source by remember { mutableStateOf<Int?>(null) }
        AlertDialog(
            onDismissRequest = { copyDialog = false },
            title = { Text("Копировать в ${Days.full[day].lowercase()}") },
            text = {
                Column {
                    Text("Текущие уроки этого дня будут заменены.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Days.full.take(6).forEachIndexed { i, name ->
                        if (i != day) {
                            val count = lessons.count { it.dayOfWeek == i + 1 }
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = count > 0) { source = i },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = source == i, onClick = { source = i }, enabled = count > 0)
                                Text(
                                    "$name · $count",
                                    color = if (count > 0) cs.onSurface else cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = source != null, onClick = { source?.let { vm.copyDay(it, day) }; copyDialog = false }) {
                    Text("Копировать")
                }
            },
            dismissButton = { TextButton(onClick = { copyDialog = false }) { Text("Отмена") } },
        )
    }

    editor?.let { target ->
        LessonEditorSheet(
            target = target,
            lessons = lessons,
            bells = bells,
            onDismiss = vm::closeEditor,
            onSave = { vm.saveLesson(it); vm.closeEditor() },
            onDelete = { vm.deleteLesson(it); vm.closeEditor() },
        )
    }
}

@Composable
private fun LessonCard(
    number: Int,
    lesson: Lesson,
    canUp: Boolean,
    canDown: Boolean,
    onEdit: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val color = Color(lesson.color)
    val info = listOfNotNull(
        "${fmtTime(lesson.startMinutes)}–${fmtTime(lesson.endMinutes)}",
        lesson.room.takeIf { it.isNotBlank() }?.let { "каб. $it" },
    ).joinToString(" · ")

    Surface(
        onClick = onEdit, shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh, border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) { Text("$number", color = color, style = MaterialTheme.typography.titleMedium) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(info, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column {
                IconButton(onClick = onUp, enabled = canUp, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Выше")
                }
                IconButton(onClick = onDown, enabled = canDown, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Ниже")
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = cs.onSurfaceVariant) }
        }
    }
}

@Composable
private fun BreakRow(gap: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bad = gap < 0
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Surface(
            onClick = onClick, shape = CircleShape,
            color = if (bad) cs.error.copy(alpha = 0.15f) else cs.surfaceContainer,
            border = BorderStroke(1.dp, if (bad) cs.error.copy(alpha = 0.5f) else cs.outlineVariant),
        ) {
            Text(
                when {
                    bad -> "Пересечение ${-gap} мин"
                    gap == 0 -> "Без перемены"
                    else -> "Перемена ${fmtDuration(gap)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (bad) cs.error else cs.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

private fun defaultTimes(day: List<Lesson>, bells: List<BellSlot>): Pair<Int, Int> {
    val b = bells.getOrNull(day.size)
    if (b != null && (day.isEmpty() || b.startMinutes >= day.last().endMinutes)) return b.startMinutes to b.endMinutes
    val s = ((day.lastOrNull()?.endMinutes ?: 500) + if (day.isEmpty()) 0 else 10).coerceAtMost(1380)
    return s to (s + 45).coerceAtMost(1439)
}

@Composable
private fun LessonEditorSheet(
    target: EditorTarget,
    lessons: List<Lesson>,
    bells: List<BellSlot>,
    onDismiss: () -> Unit,
    onSave: (Lesson) -> Unit,
    onDelete: (Lesson) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val initial = target.lesson
    val dayLessons = remember(lessons, target.day) {
        lessons.filter { it.dayOfWeek == target.day + 1 }.sortedBy { it.startMinutes }
    }
    val defaults = remember(target) { defaultTimes(dayLessons, bells) }

    var subject by remember(target) { mutableStateOf(initial?.subject ?: "") }
    var room by remember(target) { mutableStateOf(initial?.room ?: "") }
    var start by remember(target) { mutableIntStateOf(initial?.startMinutes ?: defaults.first) }
    var end by remember(target) { mutableIntStateOf(initial?.endMinutes ?: defaults.second) }
    var color by remember(target) {
        mutableIntStateOf(initial?.color ?: SubjectColors.palette[dayLessons.size % SubjectColors.palette.size])
    }
    var error by remember(target) { mutableStateOf<String?>(null) }
    var picking by remember(target) { mutableIntStateOf(0) } // 1 = начало, 2 = конец

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surfaceContainer,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                (if (initial == null) "Новый урок" else "Урок") + " · ${Days.full[target.day].lowercase()}",
                style = MaterialTheme.typography.headlineSmall,
            )

            OutlinedTextField(
                value = subject, onValueChange = { subject = it.take(40); error = null },
                label = { Text("Предмет") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectSuggestions.forEach { name ->
                    AssistChip(onClick = { subject = name; color = SubjectColors.forSubject(name); error = null }, label = { Text(name) })
                }
            }
            OutlinedTextField(
                value = room, onValueChange = { room = it.take(12) },
                label = { Text("Кабинет") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeButton("Начало", start, Modifier.weight(1f)) { picking = 1 }
                TimeButton("Конец", end, Modifier.weight(1f)) { picking = 2 }
            }

            if (bells.isNotEmpty()) {
                Text("По расписанию звонков", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    bells.forEach { b ->
                        FilterChip(
                            selected = start == b.startMinutes && end == b.endMinutes,
                            onClick = { start = b.startMinutes; end = b.endMinutes; error = null },
                            label = { Text("${b.number} · ${fmtTime(b.startMinutes)}") },
                        )
                    }
                }
            }

            Text("Цвет предмета", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SubjectColors.palette.forEach { c -> ColorDot(Color(c), selected = c == color) { color = c } }
            }

            error?.let { Text(it, color = cs.error, style = MaterialTheme.typography.bodyMedium) }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (initial != null) {
                    TextButton(onClick = { onDelete(initial) }) { Text("Удалить", color = cs.error) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Отмена") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (subject.isBlank()) {
                        error = "Введите название предмета"
                    } else if (end <= start) {
                        error = "Конец урока должен быть позже начала"
                    } else {
                        onSave(
                            Lesson(
                                id = initial?.id ?: 0L,
                                dayOfWeek = target.day + 1,
                                subject = subject.trim(),
                                room = room.trim(),
                                startMinutes = start,
                                endMinutes = end,
                                color = color,
                            )
                        )
                    }
                }) { Text("Сохранить") }
            }
        }
    }

    if (picking != 0) {
        val isStart = picking == 1
        TimePickDialog(
            title = if (isStart) "Начало урока" else "Конец урока",
            initial = if (isStart) start else end,
            onDismiss = { picking = 0 },
            onConfirm = { t ->
                if (isStart) {
                    val length = (end - start).coerceAtLeast(5)
                    start = t
                    if (end <= start) end = (start + length).coerceAtMost(1439)
                } else end = t
                error = null
                picking = 0
            },
        )
    }
}
