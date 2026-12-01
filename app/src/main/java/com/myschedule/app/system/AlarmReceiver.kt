package com.myschedule.app.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.myschedule.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        val action = intent.action
        val title = intent.getStringExtra(Scheduler.EXTRA_TITLE)
        val text = intent.getStringExtra(Scheduler.EXTRA_TEXT)
        val type = intent.getIntExtra(Scheduler.EXTRA_TYPE, 1)
        val trigger = intent.getLongExtra(Scheduler.EXTRA_TRIGGER, 0L)

        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (action == Scheduler.ACTION_NOTIFY && title != null && text != null) {
                    // Если система сильно задержала будильник (Doze), устаревшее напоминание не показываем.
                    if (abs(System.currentTimeMillis() - trigger) < 10 * 60_000L) {
                        NotificationHelper.show(app, type, title, text)
                    }
                    val fired = LocalDateTime.ofInstant(Instant.ofEpochMilli(trigger), ZoneId.systemDefault())
                    Scheduler.rescheduleAll(app, after = fired)
                } else {
                    Scheduler.rescheduleAll(app)
                }
                WidgetUpdater.updateAll(app)
            } finally {
                result.finish()
            }
        }
    }
}
