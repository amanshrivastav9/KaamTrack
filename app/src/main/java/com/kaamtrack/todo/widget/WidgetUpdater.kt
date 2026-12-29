package com.kaamtrack.todo.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.kaamtrack.todo.R

object WidgetUpdater {
    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, KaamTrackWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_task_list)
        ids.forEach { appWidgetId ->
            KaamTrackWidgetProvider.updateSingleWidget(context, manager, appWidgetId)
        }
    }
}
