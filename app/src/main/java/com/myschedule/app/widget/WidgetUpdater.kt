package com.myschedule.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { SmallScheduleWidget().updateAll(context) }
        runCatching { MediumScheduleWidget().updateAll(context) }
        runCatching { LargeScheduleWidget().updateAll(context) }
    }
}
