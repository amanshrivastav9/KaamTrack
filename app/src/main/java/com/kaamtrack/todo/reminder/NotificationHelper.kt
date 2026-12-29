package com.kaamtrack.todo.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kaamtrack.todo.MainActivity
import com.kaamtrack.todo.R
import com.kaamtrack.todo.data.TaskBucket
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskItem
import com.kaamtrack.todo.data.TaskPriority

object NotificationHelper {

    const val CHANNEL_REMINDERS = "kaamtrack_reminders"
    const val CHANNEL_FOLLOW_UPS = "kaamtrack_follow_ups"
    const val CHANNEL_SUMMARY = "kaamtrack_daily_summary"

    const val ACTION_NOTIF_PLUS_25 = "com.kaamtrack.todo.ACTION_NOTIF_PLUS_25"
    const val ACTION_NOTIF_COMPLETE = "com.kaamtrack.todo.ACTION_NOTIF_COMPLETE"
    const val ACTION_NOTIF_SNOOZE = "com.kaamtrack.todo.ACTION_NOTIF_SNOOZE"

    const val EXTRA_OPEN_FOLLOW_UP_TASK_ID = "open_follow_up_task_id"
    const val EXTRA_OPEN_ADD_TASK = "open_add_task"

    private const val MORNING_SUMMARY_NOTIF_ID = 9_500

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Deadline Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Task ki deadline par ya usse pehle reminder notification"
            enableVibration(true)
        }

        val followUpChannel = NotificationChannel(
            CHANNEL_FOLLOW_UPS,
            "Follow-Up Check-ins",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Kitna kaam hua? Regular follow-up check-ins jab tak task complete na ho"
            enableVibration(true)
        }

        val summaryChannel = NotificationChannel(
            CHANNEL_SUMMARY,
            "Daily Morning Summary",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Roz subah purane aur aaj ke tasks ka summary plan"
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(followUpChannel)
        manager.createNotificationChannel(summaryChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showReminderNotification(context: Context, task: TaskItem, isFollowUp: Boolean) {
        if (!hasNotificationPermission(context)) return

        val notifId = notificationIdFor(task.id)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_FOLLOW_UP_TASK_ID, task.id)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dueText = TaskDateHelper.formatDeadlineBadge(task)
        val title = if (isFollowUp) {
            "Follow-up: Kitna kaam hua?"
        } else {
            "${task.category.emoji} Reminder: ${task.title}"
        }
        val body = if (isFollowUp) {
            "${task.category.emoji} ${task.title} • Abhi ${task.progressPercent}% hua ($dueText)"
        } else {
            "Deadline: $dueText • Progress: ${task.progressPercent}%"
        }

        val channelId = if (isFollowUp) CHANNEL_FOLLOW_UPS else CHANNEL_REMINDERS

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .setProgress(100, task.progressPercent.coerceIn(0, 100), false)
            .addAction(0, "+25%", buildActionIntent(context, task.id, ACTION_NOTIF_PLUS_25, notifId * 10 + 1))
            .addAction(0, "Ho Gaya", buildActionIntent(context, task.id, ACTION_NOTIF_COMPLETE, notifId * 10 + 2))
            .addAction(0, "1h Baad", buildActionIntent(context, task.id, ACTION_NOTIF_SNOOZE, notifId * 10 + 3))

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; ignore safely.
        }
    }

    fun showMorningSummaryNotification(context: Context, allTasks: List<TaskItem>) {
        if (!hasNotificationPermission(context)) return

        val now = System.currentTimeMillis()
        val pending = allTasks.filter { !it.isCompleted }
        val overdue = pending.count { TaskDateHelper.computeBucket(it, now) == TaskBucket.OVERDUE }
        val today = pending.count { TaskDateHelper.computeBucket(it, now) == TaskBucket.TODAY }
        val highPriority = pending.count { it.priority == TaskPriority.HIGH }
        val topTask = pending.maxByOrNull { TaskDateHelper.computeUrgencyScore(it, now) }

        val title = "Subah ka Plan: ${pending.size} pending kaam"
        val summaryLine = "$overdue purane • $today aaj due • $highPriority zaroori"
        val body = if (topTask != null) {
            "$summaryLine\nSabse pehle: ${topTask.category.emoji} ${topTask.title} (${topTask.progressPercent}%)"
        } else {
            "Aaj koi pending task nahi hai! Enjoy your day."
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            MORNING_SUMMARY_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(summaryLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPending)

        try {
            NotificationManagerCompat.from(context).notify(MORNING_SUMMARY_NOTIF_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; ignore safely.
        }
    }

    fun dismissNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(notificationIdFor(taskId))
    }

    private fun buildActionIntent(
        context: Context,
        taskId: Long,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notificationIdFor(taskId: Long): Int = (1000L + (taskId % 100_000L)).toInt()
}
