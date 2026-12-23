package com.cadence.subreminder.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.cadence.subreminder.MainActivity
import com.cadence.subreminder.R
import com.cadence.subreminder.data.SubscriptionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_WIDGET_ITEM_CLICK) return

        val cmd = intent.getStringExtra(EXTRA_CMD) ?: CMD_OPEN_APP
        when (cmd) {
            CMD_TOGGLE_RENEW -> {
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

            CMD_FLIP_NEXT -> {
                val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                val layoutRes = intent.getIntExtra(EXTRA_LAYOUT_RES, 0)
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && layoutRes != 0) {
                    val rv = RemoteViews(context.packageName, layoutRes)
                    rv.showNext(R.id.widget_flipper_view)
                    AppWidgetManager.getInstance(context).partiallyUpdateAppWidget(widgetId, rv)
                    return
                }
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
        const val EXTRA_LAYOUT_RES = "extra_layout_res"
        const val CMD_OPEN_APP = "open_app"
        const val CMD_TOGGLE_RENEW = "toggle_renew"
        const val CMD_FLIP_NEXT = "flip_next"
    }
}
