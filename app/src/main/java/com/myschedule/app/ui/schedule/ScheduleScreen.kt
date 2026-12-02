@file:OptIn(ExperimentalMaterial3Api::class)

package com.myschedule.app.ui.schedule

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.BellSlot
import com.myschedule.app.data.Lesson
import com.myschedule.app.data.SubjectColors
import com.myschedule.app.domain.Days
import com.myschedule.app.domain.IconChoices
import com.myschedule.app.domain.displayIcon
import com.myschedule.app.domain.fmtDuration
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.domain.iconFor
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.ColorDot
import com.myschedule.app.ui.ConfirmDialog
import com.myschedule.app.ui.DayChips
import com.myschedule.app.ui.EditorTarget
import com.myschedule.app.ui.EmojiTile
import com.myschedule.app.ui.Panel
import com.myschedule.app.ui.PrimaryButton
import com.myschedule.app.ui.SecondaryButton
import com.myschedule.app.ui.StepperDialog
import com.myschedule.app.ui.TimeButton
import com.myschedule.app.ui.TimePickDialog
import com.myschedule.app.ui.appear
import com.myschedule.app.ui.rememberHaptics
import com.myschedule.app.ui.theme.AppTheme
import com.myschedule.app.ui.theme.headText
import java.time.LocalDate

private val SubjectSuggestions = listOf(
    "Математика", "Алгебра", "Геометрия", "Русский язык", "Литература", "Английский язык",
    "Физика", "Химия", "Биология", "География", "История", "Обществознание",
    "Информатика", "Физкультура", "Музыка", "ИЗО", "Технология", "Классный час",
)

@Composable
fun ScheduleScreen(vm: AppViewModel, padding: PaddingValues) {
    val t = AppTheme.tokens
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val bells by vm.bells.collectAsStateWithLifecycle()
    val day by vm.scheduleDay.collectAsStateWithLifecycle()
    val editor by vm.editor.collectAsStateWithLifecycle()
    val todayIdx = remember { LocalDate.now().dayOfWeek.value - 1 }
    val haptic = rememberHaptics()
    val position by animateFloatAsState(day.toFloat(), spring(dampingRatio = 0.75f, stiffness = 400f), label = "dayPos")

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
    ) {
        item(key = "title") {
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    headText("Расписание"), style = MaterialTheme.typography.headlineLarge,
                    color = t.text, modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Меню", tint = t.text)
                    }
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
            DayChips(
                position = position, today = todayIdx, days = 6,
                onSelect = { haptic(); vm.selectDay(it) },
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }
        item(key = "summary") {
            val text = if (dayLessons.isEmpty()) "Уроков нет"
            else "${dayLessons.size} · ${fmtTime(dayLessons.first().startMinutes)}–${fmtTime(dayLessons.last().endMinutes)}"
            Text(
                "${Days.full[day]} · $text",
                style = MaterialTheme.typography.titleMedium, color = t.muted,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }

        if (dayLessons.isEmpty()) {
            item(key = "empty") {
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("🗓️", fontSize = 36.sp)
                        Text("Здесь пока пусто", style = MaterialTheme.typography.titleLarge, color = t.text)
                        Text(
                            "Добавьте первый урок кнопкой «Урок» или скопируйте расписание другого дня.",
                            style = MaterialTheme.typography.bodyMedium, color = t.muted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(onClick = { vm.openEditor(null) }) { Text("Добавить урок") }
                            SecondaryButton(onClick = { copyDialog = true }) { Text("Копировать") }
                        }
                    }
                }
            }
        }

        itemsIndexed(dayLessons, key = { _, l -> l.id }) { i, l ->
            Column(Modifier.appear(i)) {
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
                    Text("Текущие уроки этого дня будут заменены.", style = MaterialTheme.typography.bodyMedium, color = t.muted)
                    Spacer(Modifier.height(8.dp))
                    Days.full.take(6).forEachIndexed { i, name ->
                        if (i != day) {
                            val count = lessons.count { it.dayOfWeek == i + 1 }
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = count > 0) { source = i },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = source == i, onClick = { source = i }, enabled = count > 0)
                                Text("$name · $count", color = if (count > 0) t.text else t.muted)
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
    val t = AppTheme.tokens
    val color = Color(lesson.color)
    val info = listOfNotNull(
        "$number · ${fmtTime(lesson.startMinutes)}–${fmtTime(lesson.endMinutes)}",
        lesson.room.takeIf { it.isNotBlank() }?.let { "каб. $it" },
    ).joinToString(" · ")

    Panel(Modifier.fillMaxWidth(), onClick = onEdit) {
        Row(
            Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmojiTile(lesson.displayIcon(), 46.dp, color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(lesson.subject, style = MaterialTheme.typography.titleMedium, color = t.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(info, style = MaterialTheme.typography.bodyMedium, color = t.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (lesson.note.isNotBlank()) {
                    Text("📌 ${lesson.note}", style = MaterialTheme.typography.labelMedium, color = t.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Column {
                IconButton(onClick = onUp, enabled = canUp, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Выше", tint = t.text)
                }
                IconButton(onClick = onDown, enabled = canDown, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Ниже", tint = t.text)
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = t.muted) }
        }
    }
}

@Composable
private fun BreakRow(gap: Int, onClick: () -> Unit) {
    val t = AppTheme.tokens
    val cs = MaterialTheme.colorScheme
    val bad = gap < 0
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Panel(onClick = onClick, borderColor = if (bad) cs.error.copy(alpha = 0.6f) else null) {
            Text(
                when {
                    bad -> "Пересечение ${-gap} мин"
                    gap == 0 -> "Без перемены"
                    else -> "Перемена ${fmtDuration(gap)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (bad) cs.error else t.muted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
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
private fun IconCell(emoji: String, selected: Boolean, onClick: () -> Unit) {
    val t = AppTheme.tokens
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.size(46.dp).clip(shape)
            .background(if (selected) t.accent.copy(alpha = 0.18f) else t.text.copy(alpha = 0.06f))
            .border(if (selected) 2.dp else 1.dp, if (selected) t.accent else t.border, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = 22.sp) }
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
    val t = AppTheme.tokens
    val cs = MaterialTheme.colorScheme
    val initial = target.lesson
    val dayLessons = remember(lessons, target.day) {
        lessons.filter { it.dayOfWeek == target.day + 1 }.sortedBy { it.startMinutes }
    }
    val defaults = remember(target) { defaultTimes(dayLessons, bells) }

    var subject by remember(target) { mutableStateOf(initial?.subject ?: "") }
    var room by remember(target) { mutableStateOf(initial?.room ?: "") }
    var note by remember(target) { mutableStateOf(initial?.note ?: "") }
    var icon by remember(target) { mutableStateOf(initial?.icon ?: "") }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiTile(icon.ifBlank { iconFor(subject) }, 52.dp, Color(color))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        if (initial == null) "Новый урок" else "Урок",
                        style = MaterialTheme.typography.headlineSmall, color = t.text,
                    )
                    Text(Days.full[target.day], style = MaterialTheme.typography.bodyMedium, color = t.muted)
                }
            }

            OutlinedTextField(
                value = subject, onValueChange = { subject = it.take(40); error = null },
                label = { Text("Предмет") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubjectSuggestions.forEach { name ->
                    AssistChip(
                        onClick = { subject = name; color = SubjectColors.forSubject(name); icon = ""; error = null },
                        label = { Text(name) },
                    )
                }
            }
            OutlinedTextField(
                value = room, onValueChange = { room = it.take(12) },
                label = { Text("Кабинет") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )
            OutlinedTextField(
                value = note, onValueChange = { note = it.take(100) },
                label = { Text("Заметка или домашнее задание") }, maxLines = 2, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeButton("Начало", start, Modifier.weight(1f)) { picking = 1 }
                TimeButton("Конец", end, Modifier.weight(1f)) { picking = 2 }
            }

            if (bells.isNotEmpty()) {
                Text("По расписанию звонков", style = MaterialTheme.typography.labelMedium, color = t.muted)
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

            Text("Иконка", style = MaterialTheme.typography.labelMedium, color = t.muted)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = icon.isBlank(), onClick = { icon = "" },
                    label = { Text("Авто ${iconFor(subject)}") },
                )
                IconChoices.forEach { e -> IconCell(e, selected = icon == e) { icon = e } }
            }

            Text("Цвет предмета", style = MaterialTheme.typography.labelMedium, color = t.muted)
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
                PrimaryButton(onClick = {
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
                                icon = icon,
                                note = note.trim(),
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
            onConfirm = { time ->
                if (isStart) {
                    val length = (end - start).coerceAtLeast(5)
                    start = time
                    if (end <= start) end = (start + length).coerceAtMost(1439)
                } else {
                    end = time
                }
                error = null
                picking = 0
            },
        )
    }
}
