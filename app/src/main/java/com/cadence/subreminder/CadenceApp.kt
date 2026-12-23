package com.cadence.subreminder

import android.app.Application
import com.cadence.subreminder.worker.ReminderWorker

class CadenceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderWorker.ensureChannel(this)
        ReminderWorker.scheduleDaily(this)
    }
}
