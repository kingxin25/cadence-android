package com.cadence.subreminder.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cadence.subreminder.MainActivity
import com.cadence.subreminder.data.SubscriptionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_ITEM_CLICK) return

        val cmd = intent.getStringExtra(EXTRA_CMD) ?: CMD_OPEN_APP
        val appCtx = context.applicationContext

        when (cmd) {
            CMD_TOGGLE_RENEW -> {
                val subId = intent.getLongExtra(EXTRA_SUB_ID, -1L)
                if (subId > 0L) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            SubscriptionRepository(appCtx).toggleManualRenew(subId)
                            WidgetSelfHealReceiver.scheduleNextSync(appCtx)
                        } finally {
                            pending.finish()
                        }
                    }
                    return
                }
            }

            CMD_FORCE_REFRESH -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val subs = SubscriptionRepository(appCtx).getEnrichedNow()
                        WidgetRefreshHelper.updateAll(appCtx)
                        WidgetSelfHealReceiver.scheduleNextSync(appCtx)
                        if (subs.isEmpty()) {
                            launchApp(appCtx)
                        }
                    } finally {
                        pending.finish()
                    }
                }
                return
            }
        }

        launchApp(appCtx)
    }

    private fun launchApp(context: Context) {
        val launch = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        context.startActivity(launch)
    }

    companion object {
        const val ACTION_WIDGET_ITEM_CLICK = "com.cadence.subreminder.ACTION_WIDGET_ITEM_CLICK"
        const val EXTRA_CMD = "extra_cmd"
        const val EXTRA_SUB_ID = "extra_sub_id"
        const val CMD_OPEN_APP = "open_app"
        const val CMD_TOGGLE_RENEW = "toggle_renew"
        const val CMD_FORCE_REFRESH = "force_refresh"
    }
}
