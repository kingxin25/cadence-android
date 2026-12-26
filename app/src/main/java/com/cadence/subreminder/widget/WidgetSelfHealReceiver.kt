package com.cadence.subreminder.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.cadence.subreminder.worker.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Multi-channel self-healing receiver for Samsung One UI & aggressive Android ROMs.
 * Automatically re-populates StackView RemoteCollectionItems on boot, app update,
 * midnight date rollover, timezone/time change, and periodic Doze-safe AlarmManager pulses.
 */
class WidgetSelfHealReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appCtx = context.applicationContext

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == ACTION_PERIODIC_WIDGET_SYNC
        ) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    WidgetRefreshHelper.updateAll(appCtx)
                    ReminderWorker.scheduleDaily(appCtx)
                    scheduleNextSync(appCtx)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_PERIODIC_WIDGET_SYNC = "com.cadence.subreminder.ACTION_PERIODIC_WIDGET_SYNC"
        private const val REQUEST_CODE_SYNC = 4091
        private const val INTERVAL_MS = 30L * 60L * 1000L // 30 minutes

        fun scheduleNextSync(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, WidgetSelfHealReceiver::class.java).apply {
                action = ACTION_PERIODIC_WIDGET_SYNC
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_SYNC,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + INTERVAL_MS
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pi
                )
            }
        }
    }
}
