@file:OptIn(ExperimentalMaterial3Api::class)

package com.myschedule.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.ThemeMode
import com.myschedule.app.system.NotificationHelper
import com.myschedule.app.system.Scheduler
import com.myschedule.app.ui.AppCard
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.ConfirmDialog
import com.myschedule.app.ui.SectionTitle
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: AppViewModel, padding: PaddingValues, onOpenBells: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val s by vm.settings.collectAsStateWithLifecycle()

    var notifGranted by remember { mutableStateOf(NotificationHelper.hasPermission(ctx)) }
    var exactOk by remember { mutableStateOf(Scheduler.canScheduleExact(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifGranted = NotificationHelper.hasPermission(ctx)
        exactOk = Scheduler.canScheduleExact(ctx)
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }
    var confirmSample by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(
                start = 20.dp, end = 20.dp,
                top = padding.calculateTopPadding() + 16.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(6.dp))

        // ---------- Тема ----------
        SectionTitle("Тема")
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val options = listOf(ThemeMode.DARK to "Тёмная", ThemeMode.LIGHT to "Светлая", ThemeMode.SYSTEM to "Системная")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, (mode, label) ->
                        SegmentedButton(
                            selected = s.theme == mode,
                            onClick = { vm.setTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        ) { Text(label) }
                    }
                }
                Text(
                    "Тема применяется и к виджетам на рабочем столе.",
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                )
            }
        }

        // ---------- Уведомления ----------
        SectionTitle("Уведомления")
        AppCard(Modifier.fillMaxWidth()) {
            SwitchRow("Уведомления об уроках", "Напоминания приходят даже при закрытом приложении", s.notificationsEnabled) {
                vm.setNotificationsEnabled(it)
            }
            HorizontalDivider(color = cs.outlineVariant)
            SwitchRow("За 5 минут до урока", null, s.notifyBefore, s.notificationsEnabled) { vm.setNotifyBefore(it) }
            SwitchRow("В начале урока", null, s.notifyStart, s.notificationsEnabled) { vm.setNotifyStart(it) }
            SwitchRow("В конце урока", "Покажет, какой урок дальше", s.notifyEnd, s.notificationsEnabled) { vm.setNotifyEnd(it) }
        }

        if (!notifGranted) {
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Нет разрешения на уведомления", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Без него Android не покажет напоминания.",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }) { Text("Разрешить") }
                        OutlinedButton(onClick = {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                            )
                        }) { Text("Системные") }
                    }
                }
            }
        }

        if (!exactOk) {
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Точные напоминания выключены", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Сейчас Android может задерживать уведомления на несколько минут. " +
                            "Разрешите «Будильники и напоминания», чтобы они приходили секунда в секунду.",
                        style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                    )
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            ctx.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                            )
                        }
                    }) { Text("Открыть настройку") }
                }
            }
        }

        OutlinedButton(
            onClick = {
                if (notifGranted) NotificationHelper.show(ctx, 99, "My Schedule", "Уведомления работают ✓")
                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Проверить уведомление") }

        // ---------- Звонки ----------
        SectionTitle("Звонки и перемены")
        AppCard(Modifier.fillMaxWidth(), onClick = onOpenBells) {
            Column(Modifier.padding(16.dp)) {
                Text("Настройка звонков", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Время уроков, длина перемен, быстрое создание сетки звонков.",
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                )
            }
        }

        // ---------- Данные ----------
        SectionTitle("Данные")
        AppCard(Modifier.fillMaxWidth()) {
            ActionRow("Сохранить копию расписания", "Файл JSON — можно отправить себе или сохранить в облако") {
                exporter.launch("myschedule-${LocalDate.now()}.json")
            }
            HorizontalDivider(color = cs.outlineVariant)
            ActionRow("Восстановить из копии", "Текущее расписание будет заменено") {
                importer.launch(arrayOf("*/*"))
            }
            HorizontalDivider(color = cs.outlineVariant)
            ActionRow("Загрузить пример расписания", "Быстро посмотреть, как всё работает") { confirmSample = true }
        }

        // ---------- Виджеты ----------
        SectionTitle("Виджеты")
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Как добавить на рабочий стол", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Долгое нажатие на пустом месте рабочего стола → «Виджеты» → My Schedule. " +
                        "Доступны малый (2×2), средний (4×2) и большой (4×4) размеры.",
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "My Schedule 1.0 · работает без интернета, данные хранятся только на устройстве",
            style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }

    pendingImport?.let { uri ->
        ConfirmDialog(
            title = "Восстановить расписание?",
            text = "Текущие уроки и звонки будут заменены данными из файла.",
            confirmLabel = "Восстановить",
            onDismiss = { pendingImport = null },
            onConfirm = { vm.importBackup(uri); pendingImport = null },
        )
    }
    if (confirmSample) {
        ConfirmDialog(
            title = "Загрузить пример?",
            text = "Текущее расписание будет заменено примером на все шесть дней.",
            confirmLabel = "Загрузить",
            onDismiss = { confirmSample = false },
            onConfirm = { vm.loadSample(); confirmSample = false },
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) cs.onSurface else cs.onSurfaceVariant)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant) }
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
    }
}
