package com.kaamtrack.todo.data

import android.content.Context
import com.kaamtrack.todo.reminder.ReminderScheduler
import com.kaamtrack.todo.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class TaskRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dbHelper = TaskDatabaseHelper(appContext)
    private val settingsRepo = SettingsRepository.getInstance(appContext)

    private val _tasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val tasks: StateFlow<List<TaskItem>> = _tasks.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepo.settings

    suspend fun refresh() = withContext(Dispatchers.IO) {
        _tasks.value = dbHelper.readAllTasksSync()
    }

    fun getAllTasksSync(): List<TaskItem> = dbHelper.readAllTasksSync()

    fun getTaskByIdSync(taskId: Long): TaskItem? = dbHelper.readTaskByIdSync(taskId)

    fun getSettingsSync(): AppSettings = settingsRepo.loadSync()

    suspend fun saveSettings(newSettings: AppSettings) = withContext(Dispatchers.IO) {
        settingsRepo.update(newSettings)
        ReminderScheduler.scheduleMorningSummary(appContext, newSettings)
        rescheduleAllAlarmsSync()
    }

    suspend fun saveTask(task: TaskItem, subtasks: List<Subtask>): Long = withContext(Dispatchers.IO) {
        val currentSettings = settingsRepo.loadSync()
        val savedId = dbHelper.saveTaskSync(task, subtasks, currentSettings)
        val saved = dbHelper.readTaskByIdSync(savedId)
        if (saved != null) {
            ReminderScheduler.scheduleForTask(appContext, saved, currentSettings)
        }
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
        savedId
    }

    suspend fun recordFollowUp(
        taskId: Long,
        newProgress: Int,
        note: String,
        markComplete: Boolean = false
    ): Pair<TaskItem?, TaskItem?> = withContext(Dispatchers.IO) {
        val currentSettings = settingsRepo.loadSync()
        val (updated, nextCycle) = dbHelper.recordFollowUpSync(
            taskId = taskId,
            newProgress = newProgress,
            note = note,
            markComplete = markComplete,
            settings = currentSettings
        )
        if (updated != null) {
            if (updated.isCompleted) {
                ReminderScheduler.cancelForTask(appContext, updated.id)
            } else {
                ReminderScheduler.scheduleForTask(appContext, updated, currentSettings)
            }
        }
        if (nextCycle != null) {
            ReminderScheduler.scheduleForTask(appContext, nextCycle, currentSettings)
        }
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
        Pair(updated, nextCycle)
    }

    suspend fun quickAddProgress(taskId: Long, delta: Int = 25): Pair<TaskItem?, TaskItem?> =
        withContext(Dispatchers.IO) {
            val existing = dbHelper.readTaskByIdSync(taskId) ?: return@withContext Pair(null, null)
            val target = (existing.progressPercent + delta).coerceIn(0, 100)
            val note = if (target >= 100) "Quick update se complete!" else "Quick update: +$delta% ($target%)"
            recordFollowUp(taskId, target, note, target >= 100)
        }

    suspend fun addFocusMinutes(taskId: Long, minutes: Int): TaskItem? = withContext(Dispatchers.IO) {
        val updated = dbHelper.addFocusMinutesSync(taskId, minutes)
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
        updated
    }

    suspend fun toggleSubtask(taskId: Long, subtaskId: Long, isDone: Boolean): TaskItem? =
        withContext(Dispatchers.IO) {
            val updated = dbHelper.toggleSubtaskSync(taskId, subtaskId, isDone)
            _tasks.value = dbHelper.readAllTasksSync()
            WidgetUpdater.refreshAll(appContext)
            updated
        }

    suspend fun reopenTask(taskId: Long): TaskItem? = withContext(Dispatchers.IO) {
        val currentSettings = settingsRepo.loadSync()
        val updated = dbHelper.reopenTaskSync(taskId, currentSettings)
        if (updated != null) {
            ReminderScheduler.scheduleForTask(appContext, updated, currentSettings)
        }
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
        updated
    }

    suspend fun snoozeFollowUp(taskId: Long, minutes: Long = 60): TaskItem? = withContext(Dispatchers.IO) {
        val currentSettings = settingsRepo.loadSync()
        val updated = dbHelper.snoozeFollowUpSync(taskId, minutes, currentSettings)
        if (updated != null) {
            ReminderScheduler.scheduleForTask(appContext, updated, currentSettings)
        }
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
        updated
    }

    suspend fun deleteTask(taskId: Long) = withContext(Dispatchers.IO) {
        ReminderScheduler.cancelForTask(appContext, taskId)
        dbHelper.deleteTaskSync(taskId)
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        dbHelper.exportToJsonSync()
    }

    suspend fun importJson(jsonText: String): Int = withContext(Dispatchers.IO) {
        val count = dbHelper.importFromJsonSync(jsonText)
        rescheduleAllAlarmsSync()
        _tasks.value = dbHelper.readAllTasksSync()
        WidgetUpdater.refreshAll(appContext)
        count
    }

    fun rescheduleAllAlarmsSync() {
        val currentSettings = settingsRepo.loadSync()
        ReminderScheduler.scheduleMorningSummary(appContext, currentSettings)
        dbHelper.readAllTasksSync()
            .filter { !it.isCompleted }
            .forEach { task ->
                ReminderScheduler.scheduleForTask(appContext, task, currentSettings)
            }
    }

    companion object {
        @Volatile
        private var INSTANCE: TaskRepository? = null

        fun getInstance(context: Context): TaskRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TaskRepository(context).also { INSTANCE = it }
            }
        }
    }
}
