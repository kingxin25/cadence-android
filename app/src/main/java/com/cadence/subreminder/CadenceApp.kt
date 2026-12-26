package com.cadence.subreminder

import android.app.Application
import com.cadence.subreminder.widget.WidgetRefreshHelper
import com.cadence.subreminder.widget.WidgetSelfHealReceiver
import com.cadence.subreminder.worker.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CadenceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderWorker.ensureChannel(this)
        ReminderWorker.scheduleDaily(this)
        WidgetSelfHealReceiver.scheduleNextSync(this)

        // Immediately sync desktop widgets whenever the app process starts
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { WidgetRefreshHelper.updateAll(applicationContext) }
        }
    }
}
