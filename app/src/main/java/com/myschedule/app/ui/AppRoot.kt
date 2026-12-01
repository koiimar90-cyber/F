package com.myschedule.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.myschedule.app.ui.bells.BellScheduleScreen
import com.myschedule.app.ui.home.HomeScreen
import com.myschedule.app.ui.schedule.ScheduleScreen
import com.myschedule.app.ui.settings.SettingsScreen

enum class AppTab(val label: String, val icon: ImageVector) {
    Home("Главная", Icons.Rounded.Home),
    Schedule("Расписание", Icons.Rounded.DateRange),
    Settings("Настройки", Icons.Rounded.Settings),
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val cs = MaterialTheme.colorScheme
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

    Scaffold(
        containerColor = cs.background,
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
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = cs.surfaceContainerLow) {
                AppTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { showBells = false; tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = cs.surfaceContainerHighest,
                            selectedIconColor = cs.onSurface,
                            selectedTextColor = cs.onSurface,
                            unselectedIconColor = cs.onSurfaceVariant,
                            unselectedTextColor = cs.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        val key = if (showBells) 3 else tab.ordinal
        AnimatedContent(
            targetState = key,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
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
