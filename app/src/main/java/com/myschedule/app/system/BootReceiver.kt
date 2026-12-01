package com.myschedule.app.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.myschedule.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Перезагрузка, обновление приложения, смена времени/часового пояса → заново ставим будильники. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Scheduler.rescheduleAll(app)
                WidgetUpdater.updateAll(app)
            } finally {
                result.finish()
            }
        }
    }
}
