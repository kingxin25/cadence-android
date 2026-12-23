package com.cadence.subreminder.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.cadence.subreminder.data.SubscriptionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseCadenceWidgetProvider(private val kind: String) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val subs = SubscriptionRepository(context.applicationContext).getEnrichedNow()
                appWidgetIds.forEach { id ->
                    WidgetRefreshHelper.updateSingle(context.applicationContext, appWidgetManager, id, kind, subs)
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val subs = SubscriptionRepository(context.applicationContext).getEnrichedNow()
                WidgetRefreshHelper.updateSingle(context.applicationContext, appWidgetManager, appWidgetId, kind, subs)
            } finally {
                pending.finish()
            }
        }
    }
}

class FocusWidget2x2Receiver : BaseCadenceWidgetProvider(WidgetKinds.FOCUS)
