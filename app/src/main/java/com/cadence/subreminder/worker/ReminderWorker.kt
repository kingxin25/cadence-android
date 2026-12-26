package com.cadence.subreminder.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cadence.subreminder.MainActivity
import com.cadence.subreminder.R
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.SubscriptionRepository
import com.cadence.subreminder.widget.WidgetRefreshHelper
import com.cadence.subreminder.widget.WidgetSelfHealReceiver
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = SubscriptionRepository(applicationContext)
        val subs = repo.getEnrichedNow()

        // Always refresh all 3 desktop widgets and re-arm 30-min Doze-safe self-heal alarm
        WidgetRefreshHelper.updateAll(applicationContext)
        WidgetSelfHealReceiver.scheduleNextSync(applicationContext)

        // Find subscriptions due within their configured remindDays (skip already manually renewed)
        val dueSoon = subs.filter { !it.isManualRenewed && it.daysLeft <= it.entity.remindDays }
        if (dueSoon.isNotEmpty()) {
            sendReminderNotification(dueSoon.first(), dueSoon.size)
        }
        return Result.success()
    }

    private fun sendReminderNotification(
        topSub: com.cadence.subreminder.data.EnrichedSubscription,
        totalDueCount: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priceStr = CadenceFormat.formatMoney(topSub.entity.price, topSub.currency, topSub.cycle.shortUnit)
        val modeNote = if (topSub.isManual) "请记得手动续费" else "将自动扣费"
        val title = if (totalDueCount == 1) {
            "「${topSub.entity.name}」${topSub.remainText}"
        } else {
            "${totalDueCount} 项订阅即将到期"
        }
        val body = "${topSub.entity.name}（$priceStr）将于 ${CadenceFormat.formatMonthDay(topSub.effectiveDueDate)} 到期，$modeNote。"

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_cadence_notify)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "cadence_renewal_reminders"
        private const val NOTIFICATION_ID = 202612
        private const val WORK_NAME = "cadence_daily_reminder_and_widget_sync"

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "订阅到期提醒",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "在订阅到期前按设定天数发送扣费或手动续费提醒"
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun scheduleDaily(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
