package com.kaamtrack.todo.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.kaamtrack.todo.MainActivity
import com.kaamtrack.todo.R
import com.kaamtrack.todo.data.TaskBucket
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskRepository
import com.kaamtrack.todo.reminder.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class KaamTrackWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH -> WidgetUpdater.refreshAll(context)
            ACTION_ITEM_ACTION -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                val op = intent.getStringExtra(EXTRA_ITEM_OP) ?: OP_OPEN
                if (taskId <= 0L) return

                when (op) {
                    OP_OPEN -> {
                        val openIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(NotificationHelper.EXTRA_OPEN_FOLLOW_UP_TASK_ID, taskId)
                        }
                        context.startActivity(openIntent)
                    }

                    OP_PLUS_25 -> {
                        val pending = goAsync()
                        val appContext = context.applicationContext
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                TaskRepository.getInstance(appContext).quickAddProgress(taskId, 25)
                            } finally {
                                pending.finish()
                            }
                        }
                    }

                    OP_COMPLETE -> {
                        val pending = goAsync()
                        val appContext = context.applicationContext
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                TaskRepository.getInstance(appContext).recordFollowUp(
                                    taskId = taskId,
                                    newProgress = 100,
                                    note = "Widget se complete kiya",
                                    markComplete = true
                                )
                            } finally {
                                pending.finish()
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.kaamtrack.todo.WIDGET_REFRESH"
        const val ACTION_ITEM_ACTION = "com.kaamtrack.todo.WIDGET_ITEM_ACTION"
        const val EXTRA_TASK_ID = "extra_widget_task_id"
        const val EXTRA_ITEM_OP = "extra_widget_item_op"

        const val OP_OPEN = "open"
        const val OP_PLUS_25 = "plus_25"
        const val OP_COMPLETE = "complete"

        fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_kaamtrack)

            // Read counts synchronously for header summary
            val tasks = TaskRepository.getInstance(context).getAllTasksSync()
            val pending = tasks.filter { !it.isCompleted }
            val overdueCount = pending.count { TaskDateHelper.computeBucket(it) == TaskBucket.OVERDUE }
            val todayCount = pending.count { TaskDateHelper.computeBucket(it) == TaskBucket.TODAY }

            views.setTextViewText(
                R.id.widget_summary,
                when {
                    pending.isEmpty() -> "Sab kaam clear!"
                    else -> "${pending.size} pending • $todayCount aaj"
                }
            )

            if (overdueCount > 0) {
                views.setViewVisibility(R.id.widget_overdue_pill, View.VISIBLE)
                views.setTextViewText(R.id.widget_overdue_pill, "$overdueCount purane")
            } else {
                views.setViewVisibility(R.id.widget_overdue_pill, View.GONE)
            }

            // Header click -> open app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_header_area,
                PendingIntent.getActivity(
                    context,
                    100 + appWidgetId,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            // + Add click -> open Add Task sheet directly
            val addIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(NotificationHelper.EXTRA_OPEN_ADD_TASK, true)
            }
            views.setOnClickPendingIntent(
                R.id.widget_add_btn,
                PendingIntent.getActivity(
                    context,
                    200 + appWidgetId,
                    addIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            // Refresh button
            val refreshIntent = Intent(context, KaamTrackWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            views.setOnClickPendingIntent(
                R.id.widget_refresh_btn,
                PendingIntent.getBroadcast(
                    context,
                    300 + appWidgetId,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            // Bind RemoteViewsService adapter for task list
            val serviceIntent = Intent(context, KaamTrackWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.widget_task_list, serviceIntent)
            views.setEmptyView(R.id.widget_task_list, R.id.widget_empty_view)

            // Item click template (mutable required for fillInIntent on Android 12+)
            val itemTemplate = Intent(context, KaamTrackWidgetProvider::class.java).apply {
                action = ACTION_ITEM_ACTION
            }
            val itemFlags = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val itemPending = PendingIntent.getBroadcast(
                context,
                400 + appWidgetId,
                itemTemplate,
                itemFlags
            )
            views.setPendingIntentTemplate(R.id.widget_task_list, itemPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
