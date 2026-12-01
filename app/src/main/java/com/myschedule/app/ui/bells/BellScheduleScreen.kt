package com.myschedule.app.ui.bells

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.BellSlot
import com.myschedule.app.domain.fmtDuration
import com.myschedule.app.domain.fmtTime
import com.myschedule.app.ui.AppCard
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.ConfirmDialog
import com.myschedule.app.ui.SectionTitle
import com.myschedule.app.ui.StepperDialog
import com.myschedule.app.ui.StepperRow
import com.myschedule.app.ui.TimeButton
import com.myschedule.app.ui.TimePickDialog

@Composable
fun BellScheduleScreen(vm: AppViewModel, padding: PaddingValues, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bells by vm.bells.collectAsStateWithLifecycle()

    var genStart by remember { mutableIntStateOf(510) }
    var lessonLen by remember { mutableIntStateOf(45) }
    var breakLen by remember { mutableIntStateOf(10) }
    var count by remember { mutableIntStateOf(8) }
    var bigAfter by remember { mutableIntStateOf(0) }
    var bigLen by remember { mutableIntStateOf(20) }

    var pickGenStart by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf<Pair<Int, Boolean>?>(null) } // (индекс звонка, это начало?)
    var breakIdx by remember { mutableStateOf<Int?>(null) }
    var confirmGenerate by remember { mutableStateOf(false) }
    var confirmApply by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp, end = 20.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад") }
                Text("Звонки", style = MaterialTheme.typography.headlineMedium)
            }
        }

        item(key = "gen-title") { SectionTitle("Быстрая настройка") }
        item(key = "gen") {
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Начало занятий", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TimeButton("Старт", genStart) { pickGenStart = true }
                    }
                    StepperRow("Длина урока", lessonLen, "мин", 20, 120, 5, { lessonLen = it })
                    StepperRow("Обычная перемена", breakLen, "мин", 0, 60, 5, { breakLen = it })
                    StepperRow("Количество уроков", count, "", 1, 12, 1, { count = it; if (bigAfter >= it) bigAfter = 0 })
                    StepperRow("Большая перемена после урока", bigAfter, "", 0, (count - 1).coerceAtLeast(0), 1, { bigAfter = it }, zeroLabel = "нет")
                    if (bigAfter > 0) StepperRow("Длина большой перемены", bigLen, "мин", 5, 60, 5, { bigLen = it })
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = { confirmGenerate = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Создать расписание звонков")
                    }
                }
            }
        }

        item(key = "bells-title") { SectionTitle("Звонки · ${bells.size}") }

        itemsIndexed(bells, key = { _, b -> "b${b.number}" }) { i, b ->
            Column {
                BellRow(b, onStart = { pick = i to true }, onEnd = { pick = i to false }, onDelete = { vm.deleteBell(b.number) })
                val next = bells.getOrNull(i + 1)
                if (next != null) {
                    val gap = next.startMinutes - b.endMinutes
                    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            onClick = { breakIdx = i }, shape = CircleShape,
                            color = if (gap < 0) cs.error.copy(alpha = 0.15f) else cs.surfaceContainer,
                            border = BorderStroke(1.dp, if (gap < 0) cs.error.copy(alpha = 0.5f) else cs.outlineVariant),
                        ) {
                            Text(
                                when {
                                    gap < 0 -> "Пересечение ${-gap} мин"
                                    gap == 0 -> "Без перемены"
                                    else -> "Перемена ${fmtDuration(gap)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (gap < 0) cs.error else cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                OutlinedButton(
                    onClick = {
                        val last = bells.maxByOrNull { it.number }
                        val s = ((last?.endMinutes ?: 500) + if (last == null) 0 else 10).coerceAtMost(1380)
                        vm.saveBell(BellSlot((last?.number ?: 0) + 1, s, (s + 45).coerceAtMost(1439)))
                    },
                    enabled = bells.size < 12,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Добавить звонок") }
                Button(onClick = { confirmApply = true }, enabled = bells.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text("Применить ко всем дням")
                }
                Text(
                    "N-й урок каждого дня получит время N-го звонка. Предметы и кабинеты не меняются.",
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                )
            }
        }
    }

    // ---------- диалоги ----------
    if (pickGenStart) {
        TimePickDialog("Начало первого урока", genStart, { pickGenStart = false }) { genStart = it; pickGenStart = false }
    }

    pick?.let { (index, isStart) ->
        val b = bells.getOrNull(index)
        if (b == null) pick = null
        else TimePickDialog(
            title = if (isStart) "Начало урока ${b.number}" else "Конец урока ${b.number}",
            initial = if (isStart) b.startMinutes else b.endMinutes,
            onDismiss = { pick = null },
            onConfirm = { t ->
                if (isStart) {
                    val len = (b.endMinutes - b.startMinutes).coerceAtLeast(5)
                    vm.saveBell(b.copy(startMinutes = t, endMinutes = if (b.endMinutes <= t) (t + len).coerceAtMost(1439) else b.endMinutes))
                } else if (t > b.startMinutes) {
                    vm.saveBell(b.copy(endMinutes = t))
                }
                pick = null
            },
        )
    }

    breakIdx?.let { i ->
        val a = bells.getOrNull(i)
        val b = bells.getOrNull(i + 1)
        if (a == null || b == null) breakIdx = null
        else StepperDialog(
            title = "Перемена после урока ${a.number}",
            initial = (b.startMinutes - a.endMinutes).coerceAtLeast(0),
            min = 0, max = 90, step = 5, unit = "мин",
            onDismiss = { breakIdx = null },
            onConfirm = { vm.setBellBreak(i, it); breakIdx = null },
        )
    }

    if (confirmGenerate) {
        ConfirmDialog(
            title = "Заменить звонки?",
            text = "Текущая сетка звонков будет заменена новой ($count ур.). Уроки в расписании не изменятся, пока вы не примените звонки.",
            confirmLabel = "Создать",
            onDismiss = { confirmGenerate = false },
            onConfirm = {
                vm.createBellSchedule(genStart, lessonLen, breakLen, count, bigAfter, bigLen)
                confirmGenerate = false
            },
        )
    }

    if (confirmApply) {
        ConfirmDialog(
            title = "Применить ко всем дням?",
            text = "Время всех уроков будет заменено временем соответствующих звонков.",
            confirmLabel = "Применить",
            onDismiss = { confirmApply = false },
            onConfirm = { vm.applyBells(); confirmApply = false },
        )
    }
}

@Composable
private fun BellRow(bell: BellSlot, onStart: () -> Unit, onEnd: () -> Unit, onDelete: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp), color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant), modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${bell.number}", style = MaterialTheme.typography.titleLarge, color = cs.onSurfaceVariant, modifier = Modifier.width(30.dp))
            TimeButton("Начало", bell.startMinutes, Modifier.weight(1f), onStart)
            Spacer(Modifier.width(8.dp))
            TimeButton("Конец", bell.endMinutes, Modifier.weight(1f), onEnd)
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = cs.onSurfaceVariant) }
        }
    }
}
