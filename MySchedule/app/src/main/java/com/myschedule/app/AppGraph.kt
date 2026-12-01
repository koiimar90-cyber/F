package com.myschedule.app

import android.content.Context
import com.myschedule.app.data.AppDatabase
import com.myschedule.app.data.ScheduleRepository
import com.myschedule.app.data.SettingsStore

/** Простой контейнер зависимостей: один экземпляр на процесс (приложение, виджеты, ресиверы). */
class AppGraph(context: Context) {
    private val appContext = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.build(appContext) }
    val settings = SettingsStore(appContext)
    val repository: ScheduleRepository by lazy { ScheduleRepository(appContext, database.dao(), settings) }
}

val Context.appGraph: AppGraph get() = (applicationContext as App).graph
