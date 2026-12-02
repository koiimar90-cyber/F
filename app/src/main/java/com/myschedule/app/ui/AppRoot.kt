package com.myschedule.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.myschedule.app.ui.bells.BellScheduleScreen
import com.myschedule.app.ui.home.HomeScreen
import com.myschedule.app.ui.schedule.ScheduleScreen
import com.myschedule.app.ui.settings.SettingsScreen
import com.myschedule.app.ui.theme.AppBackground
import com.myschedule.app.ui.theme.AppTheme
import com.myschedule.app.ui.theme.buttonShape
import kotlin.math.abs

enum class AppTab(val label: String, val icon: ImageVector) {
    Home("Главная", Icons.Rounded.Home),
    Schedule("Расписание", Icons.Rounded.DateRange),
    Settings("Настройки", Icons.Rounded.Settings),
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val t = AppTheme.tokens
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(AppTab.Home) }
    var showBells by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { m ->
            val r = snackbar.showSnackbar(m.text, m.actionLabel, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) m.onAction?.invoke()
        }
    }

    // Разрешение на уведомления (Android 13+) запрашиваем при первом запуске.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    BackHandler(enabled = showBells) { showBells = false }

    AppBackground {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = t.text,
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                AnimatedVisibility(
                    visible = tab == AppTab.Schedule && !showBells,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { vm.openEditor(null) },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Урок") },
                        shape = buttonShape(),
                        containerColor = t.accent,
                        contentColor = t.onAccent,
                    )
                }
            },
            bottomBar = { FloatingNavBar(tab.ordinal) { showBells = false; tab = AppTab.entries[it] } },
        ) { padding ->
            val key = if (showBells) 3 else tab.ordinal
            AnimatedContent(
                targetState = key,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 10 * dir } + fadeIn(tween(320))) togetherWith
                        (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 10 * dir } + fadeOut(tween(200)))
                },
                label = "screens",
            ) { k ->
                when (k) {
                    0 -> HomeScreen(vm, padding) { tab = AppTab.Schedule }
                    1 -> ScheduleScreen(vm, padding)
                    2 -> SettingsScreen(vm, padding) { showBells = true }
                    else -> BellScheduleScreen(vm, padding) { showBells = false }
                }
            }
        }
    }
}

/** Плавающая панель навигации: цветная «таблетка» скользит между разделами. */
@Composable
private fun FloatingNavBar(selected: Int, onSelect: (Int) -> Unit) {
    val t = AppTheme.tokens
    val haptic = rememberHaptics()
    val barShape = RoundedCornerShape(t.radius.coerceAtMost(30).dp)
    val pillShape = RoundedCornerShape(t.radius.coerceAtMost(24).dp)
    val barColor = t.cardHigh.compositeOver(t.background).copy(alpha = 0.94f)

    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(66.dp).clip(barShape).background(barColor).border(1.dp, t.border, barShape)
        ) {
            val itemW = maxWidth / AppTab.entries.size
            val pos by animateFloatAsState(selected.toFloat(), spring(dampingRatio = 0.78f, stiffness = 380f), label = "nav")
            Box(
                Modifier.offset(x = itemW * pos).width(itemW).fillMaxHeight().padding(6.dp)
                    .clip(pillShape).background(Brush.horizontalGradient(listOf(t.accent, t.accent2)))
            )
            Row {
                AppTab.entries.forEachIndexed { i, tab ->
                    val k = (1f - abs(pos - i)).coerceIn(0f, 1f)
                    val fg = lerp(t.muted, t.onAccent, k)
                    Column(
                        Modifier.width(itemW).fillMaxHeight()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                haptic(); onSelect(i)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = fg)
                        Text(tab.label, style = MaterialTheme.typography.labelSmall, color = fg)
                    }
                }
            }
        }
    }
}
