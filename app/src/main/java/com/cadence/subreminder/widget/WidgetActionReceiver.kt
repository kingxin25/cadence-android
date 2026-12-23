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
        if (cmd == CMD_TOGGLE_RENEW) {
            val subId = intent.getLongExtra(EXTRA_SUB_ID, -1L)
            if (subId > 0L) {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SubscriptionRepository(context.applicationContext).toggleManualRenew(subId)
                    } finally {
                        pending.finish()
                    }
                }
                return
            }
        }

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
    }
}
