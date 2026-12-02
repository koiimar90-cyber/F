@file:OptIn(ExperimentalMaterial3Api::class)

package com.myschedule.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myschedule.app.data.AppStyle
import com.myschedule.app.data.ThemeMode
import com.myschedule.app.system.NotificationHelper
import com.myschedule.app.system.Scheduler
import com.myschedule.app.ui.AppViewModel
import com.myschedule.app.ui.ConfirmDialog
import com.myschedule.app.ui.Panel
import com.myschedule.app.ui.PrimaryButton
import com.myschedule.app.ui.SecondaryButton
import com.myschedule.app.ui.SectionTitle
import com.myschedule.app.ui.pressScale
import com.myschedule.app.ui.rememberHaptics
import com.myschedule.app.ui.theme.AppTheme
import com.myschedule.app.ui.theme.HeadingKind
import com.myschedule.app.ui.theme.headText
import com.myschedule.app.ui.theme.styleSubtitle
import com.myschedule.app.ui.theme.styleTitle
import com.myschedule.app.ui.theme.tokensFor
import java.time.LocalDate

@Composable
fun SettingsScreen(vm: AppViewModel, padding: PaddingValues, onOpenBells: () -> Unit) {
    val t = AppTheme.tokens
    val ctx = LocalContext.current
    val haptic = rememberHaptics()
    val s by vm.settings.collectAsStateWithLifecycle()
    val darkNow = when (s.theme) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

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
    var opacity by remember(s.widgetOpacity) { mutableFloatStateOf(s.widgetOpacity) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(top = padding.calculateTopPadding() + 16.dp, bottom = padding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            headText("Настройки"), style = MaterialTheme.typography.headlineLarge, color = t.text,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        SectionTitle("Стиль", Modifier.padding(horizontal = 20.dp))

        // Карточки стилей прокручиваются от края до края экрана.
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppStyle.entries.forEach { st ->
                StyleCard(st, darkNow, selected = s.style == st) { haptic(); vm.setStyle(st) }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // ---------- Тема ----------
            SectionTitle("Тема")
            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val options = listOf(ThemeMode.DARK to "Тёмная", ThemeMode.LIGHT to "Светлая", ThemeMode.SYSTEM to "Системная")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        options.forEachIndexed { i, (mode, label) ->
                            SegmentedButton(
                                selected = s.theme == mode,
                                onClick = { haptic(); vm.setTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                            ) { Text(label) }
                        }
                    }
                    Text(
                        "Стиль и тема применяются и к виджетам на рабочем столе.",
                        style = MaterialTheme.typography.bodyMedium, color = t.muted,
                    )
                }
            }

            // ---------- Оформление ----------
            SectionTitle("Оформление")
            Panel(Modifier.fillMaxWidth()) {
                SwitchRow("Живой фон", "Мягкие свечения медленно плывут за интерфейсом", s.animatedBackground) {
                    haptic(); vm.setAnimatedBackground(it)
                }
                HorizontalDivider(color = t.border)
                Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Прозрачность виджетов", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = t.text)
                        Text("${(opacity * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = t.text)
                    }
                    Slider(
                        value = opacity,
                        onValueChange = { opacity = it },
                        onValueChangeFinished = { vm.setWidgetOpacity(opacity) },
                        valueRange = 0.3f..1f,
                    )
                    Text(
                        "Меньше — виден обои телефона сквозь виджет.",
                        style = MaterialTheme.typography.bodyMedium, color = t.muted,
                    )
                }
            }

            // ---------- Уведомления ----------
            SectionTitle("Уведомления")
            Panel(Modifier.fillMaxWidth()) {
                SwitchRow("Уведомления об уроках", "Приходят даже при закрытом приложении", s.notificationsEnabled) {
                    haptic(); vm.setNotificationsEnabled(it)
                }
                HorizontalDivider(color = t.border)
                SwitchRow("За 5 минут до урока", null, s.notifyBefore, s.notificationsEnabled) { vm.setNotifyBefore(it) }
                SwitchRow("В начале урока", null, s.notifyStart, s.notificationsEnabled) { vm.setNotifyStart(it) }
                SwitchRow("В конце урока", "Покажет, какой урок дальше", s.notifyEnd, s.notificationsEnabled) { vm.setNotifyEnd(it) }
            }

            if (!notifGranted) {
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Нет разрешения на уведомления", style = MaterialTheme.typography.titleMedium, color = t.text)
                        Text(
                            "Без него Android не покажет напоминания.",
                            style = MaterialTheme.typography.bodyMedium, color = t.muted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }) { Text("Разрешить") }
                            SecondaryButton(onClick = {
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
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Точные напоминания выключены", style = MaterialTheme.typography.titleMedium, color = t.text)
                        Text(
                            "Сейчас Android может задерживать уведомления на несколько минут. " +
                                "Разрешите «Будильники и напоминания», чтобы они приходили секунда в секунду.",
                            style = MaterialTheme.typography.bodyMedium, color = t.muted,
                        )
                        PrimaryButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                ctx.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))
                                )
                            }
                        }) { Text("Открыть настройку") }
                    }
                }
            }

            SecondaryButton(
                onClick = {
                    if (notifGranted) NotificationHelper.show(ctx, 99, "My Schedule", "Уведомления работают ✓")
                    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Проверить уведомление") }

            // ---------- Звонки ----------
            SectionTitle("Звонки и перемены")
            Panel(Modifier.fillMaxWidth(), onClick = onOpenBells) {
                Column(Modifier.padding(16.dp)) {
                    Text("Настройка звонков", style = MaterialTheme.typography.titleMedium, color = t.text)
                    Text(
                        "Время уроков, длина перемен, быстрое создание сетки звонков.",
                        style = MaterialTheme.typography.bodyMedium, color = t.muted,
                    )
                }
            }

            // ---------- Данные ----------
            SectionTitle("Данные")
            Panel(Modifier.fillMaxWidth()) {
                ActionRow("Сохранить копию расписания", "Файл JSON — можно отправить себе или сохранить в облако") {
                    exporter.launch("myschedule-${LocalDate.now()}.json")
                }
                HorizontalDivider(color = t.border)
                ActionRow("Восстановить из копии", "Текущее расписание будет заменено") {
                    importer.launch(arrayOf("*/*"))
                }
                HorizontalDivider(color = t.border)
                ActionRow("Загрузить пример расписания", "Быстро посмотреть, как всё работает") { confirmSample = true }
            }

            // ---------- Виджеты ----------
            SectionTitle("Виджеты")
            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Как добавить на рабочий стол", style = MaterialTheme.typography.titleMedium, color = t.text)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Долгое нажатие на пустом месте рабочего стола → «Виджеты» → My Schedule. " +
                            "Доступны малый (2×2), средний (4×2) и большой (4×4) размеры.",
                        style = MaterialTheme.typography.bodyMedium, color = t.muted,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "My Schedule 1.1 · работает без интернета, данные хранятся только на устройстве",
                style = MaterialTheme.typography.labelMedium, color = t.muted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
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

/** Мини-превью стиля: фон, главная карточка и шрифт заголовков в натуральном виде. */
@Composable
private fun StyleCard(style: AppStyle, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
    val cur = AppTheme.tokens
    val pt = remember(style, dark) { tokensFor(style, dark) }
    val shape = RoundedCornerShape(pt.radius.coerceIn(6, 24).dp)
    val mini = RoundedCornerShape(pt.radius.coerceIn(4, 16).dp)
    val source = remember { MutableInteractionSource() }
    val borderWidth by animateDpAsState(if (selected) 2.5.dp else 1.dp, label = "styleBorder")

    Column(
        Modifier.width(136.dp).pressScale(source)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
    ) {
        Box(
            Modifier.fillMaxWidth().height(150.dp).clip(shape).background(pt.background)
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            listOf(pt.blob1, pt.blob1.copy(alpha = 0f)),
                            center = Offset(0f, 0f), radius = size.width * 1.1f,
                        )
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(pt.blob2, pt.blob2.copy(alpha = 0f)),
                            center = Offset(size.width, size.height), radius = size.width * 1.1f,
                        )
                    )
                }
                .border(borderWidth, if (selected) cur.accent else pt.border, shape)
                .padding(10.dp),
        ) {
            Column {
                Box(
                    Modifier.fillMaxWidth().height(72.dp).clip(mini)
                        .background(Brush.linearGradient(listOf(pt.hero1, pt.hero2)))
                        .border(1.dp, pt.border, mini).padding(10.dp),
                ) {
                    Column {
                        Text(
                            "8:30",
                            color = pt.onHero, fontSize = 22.sp,
                            fontFamily = pt.headFamily, fontWeight = pt.headWeight,
                            fontStyle = if (pt.heading == HeadingKind.HEAVY_ITALIC) FontStyle.Italic else FontStyle.Normal,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth(0.6f).height(5.dp).clip(CircleShape).background(pt.accent))
                    }
                }
                Spacer(Modifier.height(8.dp))
                val rowColor = pt.card.compositeOver(pt.background)
                Box(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(6.dp)).background(rowColor))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth(0.8f).height(18.dp).clip(RoundedCornerShape(6.dp)).background(rowColor))
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(cur.accent),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Check, contentDescription = null, tint = cur.onAccent, modifier = Modifier.size(14.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(styleTitle(style), style = MaterialTheme.typography.titleMedium, color = cur.text)
        Text(styleSubtitle(style), style = MaterialTheme.typography.labelMedium, color = cur.muted)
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
    val t = AppTheme.tokens
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) t.text else t.muted)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = t.muted) }
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    val t = AppTheme.tokens
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = t.text)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = t.muted)
    }
}
