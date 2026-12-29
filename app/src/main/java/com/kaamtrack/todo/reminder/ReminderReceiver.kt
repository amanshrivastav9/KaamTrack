package com.kaamtrack.todo.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kaamtrack.todo.data.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val repository = TaskRepository.getInstance(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == ReminderScheduler.ACTION_MORNING_SUMMARY) {
                    val settings = repository.getSettingsSync()
                    if (settings.morningSummaryEnabled) {
                        val allTasks = repository.getAllTasksSync()
                        NotificationHelper.showMorningSummaryNotification(appContext, allTasks)
                        // Schedule tomorrow's morning summary
                        ReminderScheduler.scheduleMorningSummary(appContext, settings)
                    }
                    return@launch
                }

                val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return@launch

                when (intent.action) {
                    ReminderScheduler.ACTION_DEADLINE_REMINDER -> {
                        val task = repository.getTaskByIdSync(taskId)
                        if (task != null && !task.isCompleted) {
                            NotificationHelper.showReminderNotification(appContext, task, isFollowUp = false)
                        }
                    }

                    ReminderScheduler.ACTION_FOLLOW_UP -> {
                        val task = repository.getTaskByIdSync(taskId)
                        if (task != null && !task.isCompleted) {
                            NotificationHelper.showReminderNotification(appContext, task, isFollowUp = true)
                            val nextMinutes = task.followUpInterval.minutes
                            if (nextMinutes > 0L) {
                                repository.snoozeFollowUp(taskId, minutes = nextMinutes)
                            }
                        }
                    }

                    NotificationHelper.ACTION_NOTIF_PLUS_25 -> {
                        repository.quickAddProgress(taskId, delta = 25)
                        NotificationHelper.dismissNotification(appContext, taskId)
                    }

                    NotificationHelper.ACTION_NOTIF_COMPLETE -> {
                        repository.recordFollowUp(
                            taskId = taskId,
                            newProgress = 100,
                            note = "Notification se complete kiya",
                            markComplete = true
                        )
                        NotificationHelper.dismissNotification(appContext, taskId)
                    }

                    NotificationHelper.ACTION_NOTIF_SNOOZE -> {
                        repository.snoozeFollowUp(taskId, minutes = 60)
                        NotificationHelper.dismissNotification(appContext, taskId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
