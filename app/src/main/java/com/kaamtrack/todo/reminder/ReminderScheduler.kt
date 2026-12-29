package com.kaamtrack.todo.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.kaamtrack.todo.data.AppSettings
import com.kaamtrack.todo.data.FollowUpInterval
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskItem

object ReminderScheduler {

    const val ACTION_DEADLINE_REMINDER = "com.kaamtrack.todo.ACTION_DEADLINE_REMINDER"
    const val ACTION_FOLLOW_UP = "com.kaamtrack.todo.ACTION_FOLLOW_UP"
    const val ACTION_MORNING_SUMMARY = "com.kaamtrack.todo.ACTION_MORNING_SUMMARY"
    const val EXTRA_TASK_ID = "extra_task_id"

    private const val MORNING_SUMMARY_REQUEST_CODE = 9_999_001

    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleMorningSummary(context: Context, settings: AppSettings) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = buildMorningSummaryPendingIntent(context)
        alarmManager.cancel(pending)

        if (!settings.morningSummaryEnabled) return
        val triggerAt = TaskDateHelper.nextMorningSummaryMillis(settings)
        scheduleExactOrFallback(alarmManager, triggerAt, pending)
    }

    fun scheduleForTask(context: Context, task: TaskItem, settings: AppSettings? = null) {
        cancelForTask(context, task.id)
        if (task.isCompleted) return

        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // 1. Deadline reminder (not shifted past deadline)
        if (task.reminderEnabled) {
            val triggerAt = TaskDateHelper.calculateReminderTriggerMillis(task)
            if (triggerAt != null && triggerAt > now + 5_000L) {
                val pending = buildAlarmPendingIntent(
                    context = context,
                    taskId = task.id,
                    action = ACTION_DEADLINE_REMINDER,
                    requestCode = deadlineRequestCode(task.id)
                )
                scheduleExactOrFallback(alarmManager, triggerAt, pending)
            }
        }

        // 2. Recurring progress follow-up ("Kitna kaam hua?"), respects Quiet Hours
        if (task.followUpInterval != FollowUpInterval.OFF) {
            val desired = task.nextFollowUpAtMillis
            val rawFollowUp = if (desired != null && desired > now + 10_000L) {
                desired
            } else {
                TaskDateHelper.calculateNextFollowUpMillis(task.followUpInterval, now, settings)
            }
            val followUpAt = if (rawFollowUp != null && settings != null && settings.quietHoursEnabled) {
                TaskDateHelper.adjustForQuietHours(rawFollowUp, settings)
            } else {
                rawFollowUp
            }
            if (followUpAt != null) {
                val pending = buildAlarmPendingIntent(
                    context = context,
                    taskId = task.id,
                    action = ACTION_FOLLOW_UP,
                    requestCode = followUpRequestCode(task.id)
                )
                scheduleExactOrFallback(alarmManager, followUpAt, pending)
            }
        }
    }

    fun cancelForTask(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(
            buildAlarmPendingIntent(context, taskId, ACTION_DEADLINE_REMINDER, deadlineRequestCode(taskId))
        )
        alarmManager.cancel(
            buildAlarmPendingIntent(context, taskId, ACTION_FOLLOW_UP, followUpRequestCode(taskId))
        )
    }

    private fun scheduleExactOrFallback(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun buildMorningSummaryPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MORNING_SUMMARY
        }
        return PendingIntent.getBroadcast(
            context,
            MORNING_SUMMARY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        taskId: Long,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun deadlineRequestCode(taskId: Long): Int = ((taskId % 100_000L) * 10L + 1L).toInt()
    private fun followUpRequestCode(taskId: Long): Int = ((taskId % 100_000L) * 10L + 2L).toInt()
}
