package com.kaamtrack.todo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kaamtrack.todo.data.TaskRepository
import com.kaamtrack.todo.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    TaskRepository.getInstance(appContext).rescheduleAllAlarmsSync()
                    WidgetUpdater.refreshAll(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
