package com.kaamtrack.todo.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import com.kaamtrack.todo.R
import com.kaamtrack.todo.data.TaskBucket
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskItem
import com.kaamtrack.todo.data.TaskRepository

class KaamTrackWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskRemoteViewsFactory(applicationContext)
    }
}

private class TaskRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<TaskItem> = emptyList()

    override fun onCreate() {
        loadItems()
    }

    override fun onDataSetChanged() {
        loadItems()
    }

    private fun loadItems() {
        val now = System.currentTimeMillis()
        items = TaskRepository.getInstance(context)
            .getAllTasksSync()
            .filter { !it.isCompleted }
            .sortedWith(
                compareBy<TaskItem> {
                    when (TaskDateHelper.computeBucket(it, now)) {
                        TaskBucket.OVERDUE -> 0
                        TaskBucket.TODAY -> 1
                        TaskBucket.UPCOMING -> 2
                        TaskBucket.COMPLETED -> 3
                    }
                }.thenBy { it.deadlineMillis }
                    .thenByDescending { it.priority.value }
            )
            .take(15)
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val task = items.getOrNull(position) ?: return RemoteViews(context.packageName, R.layout.widget_task_item)
        val views = RemoteViews(context.packageName, R.layout.widget_task_item)

        val now = System.currentTimeMillis()
        val isOverdue = TaskDateHelper.computeBucket(task, now) == TaskBucket.OVERDUE
        val dueColor = ContextCompat.getColor(
            context,
            if (isOverdue) R.color.widget_danger else R.color.widget_accent
        )

        val repeatTag = if (task.repeatRule.shortLabel.isNotEmpty()) " • ↻${task.repeatRule.shortLabel}" else ""
        views.setTextViewText(R.id.widget_row_title, "${task.category.emoji} ${task.title}")
        views.setTextViewText(R.id.widget_row_due, TaskDateHelper.formatShortWidgetDue(task, now) + repeatTag)
        views.setTextColor(R.id.widget_row_due, dueColor)
        views.setTextViewText(R.id.widget_row_percent, "${task.progressPercent}%")
        views.setProgressBar(R.id.widget_row_progress, 100, task.progressPercent.coerceIn(0, 100), false)

        // Row body opens Follow-Up sheet ("Kitna kaam hua?")
        views.setOnClickFillInIntent(
            R.id.widget_row_info,
            Intent().apply {
                putExtra(KaamTrackWidgetProvider.EXTRA_TASK_ID, task.id)
                putExtra(KaamTrackWidgetProvider.EXTRA_ITEM_OP, KaamTrackWidgetProvider.OP_OPEN)
            }
        )

        // +25% quick progress button
        views.setOnClickFillInIntent(
            R.id.widget_row_plus25,
            Intent().apply {
                putExtra(KaamTrackWidgetProvider.EXTRA_TASK_ID, task.id)
                putExtra(KaamTrackWidgetProvider.EXTRA_ITEM_OP, KaamTrackWidgetProvider.OP_PLUS_25)
            }
        )

        // Quick complete check button
        views.setOnClickFillInIntent(
            R.id.widget_row_done,
            Intent().apply {
                putExtra(KaamTrackWidgetProvider.EXTRA_TASK_ID, task.id)
                putExtra(KaamTrackWidgetProvider.EXTRA_ITEM_OP, KaamTrackWidgetProvider.OP_COMPLETE)
            }
        )

        return views
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
