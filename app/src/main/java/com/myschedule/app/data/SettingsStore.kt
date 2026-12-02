package com.myschedule.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** Визуальные стили приложения и виджетов. */
enum class AppStyle { GRAPHITE, GLASS, HOLO, CYBER, INK, GOLD }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val style: AppStyle = AppStyle.GRAPHITE,
    val animatedBackground: Boolean = true,
    val widgetOpacity: Float = 0.92f,
    val notificationsEnabled: Boolean = true,
    val notifyBefore: Boolean = true,
    val notifyStart: Boolean = true,
    val notifyEnd: Boolean = false,
)

class SettingsStore(context: Context) {
    private val store = context.applicationContext.settingsDataStore

    private val themeKey = stringPreferencesKey("theme")
    private val styleKey = stringPreferencesKey("style")
    private val liveBgKey = booleanPreferencesKey("live_bg")
    private val opacityKey = floatPreferencesKey("widget_opacity")
    private val enabledKey = booleanPreferencesKey("notif_enabled")
    private val beforeKey = booleanPreferencesKey("notif_before")
    private val startKey = booleanPreferencesKey("notif_start")
    private val endKey = booleanPreferencesKey("notif_end")

    val flow: Flow<AppSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            AppSettings(
                theme = p[themeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
                style = p[styleKey]?.let { runCatching { AppStyle.valueOf(it) }.getOrNull() } ?: AppStyle.GRAPHITE,
                animatedBackground = p[liveBgKey] ?: true,
                widgetOpacity = (p[opacityKey] ?: 0.92f).coerceIn(0.3f, 1f),
                notificationsEnabled = p[enabledKey] ?: true,
                notifyBefore = p[beforeKey] ?: true,
                notifyStart = p[startKey] ?: true,
                notifyEnd = p[endKey] ?: false,
            )
        }

    suspend fun current(): AppSettings = flow.first()

    suspend fun setTheme(mode: ThemeMode) { store.edit { it[themeKey] = mode.name } }
    suspend fun setStyle(style: AppStyle) { store.edit { it[styleKey] = style.name } }
    suspend fun setAnimatedBackground(v: Boolean) { store.edit { it[liveBgKey] = v } }
    suspend fun setWidgetOpacity(v: Float) { store.edit { it[opacityKey] = v.coerceIn(0.3f, 1f) } }
    suspend fun setNotificationsEnabled(v: Boolean) { store.edit { it[enabledKey] = v } }
    suspend fun setNotifyBefore(v: Boolean) { store.edit { it[beforeKey] = v } }
    suspend fun setNotifyStart(v: Boolean) { store.edit { it[startKey] = v } }
    suspend fun setNotifyEnd(v: Boolean) { store.edit { it[endKey] = v } }
}
