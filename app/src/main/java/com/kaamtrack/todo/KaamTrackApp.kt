package com.kaamtrack.todo

import android.app.Application
import com.kaamtrack.todo.data.SettingsRepository
import com.kaamtrack.todo.reminder.NotificationHelper
import com.kaamtrack.todo.reminder.ReminderScheduler

class KaamTrackApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        val settings = SettingsRepository.getInstance(this).loadSync()
        ReminderScheduler.scheduleMorningSummary(this, settings)
    }
}
