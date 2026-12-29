package com.kaamtrack.todo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kaamtrack.todo.data.AppSettings
import com.kaamtrack.todo.data.RepeatRule
import com.kaamtrack.todo.data.Subtask
import com.kaamtrack.todo.data.TaskBucket
import com.kaamtrack.todo.data.TaskCategory
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskInsights
import com.kaamtrack.todo.data.TaskItem
import com.kaamtrack.todo.data.TaskRepository
import com.kaamtrack.todo.reminder.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val selectedBucket: TaskBucket = TaskBucket.TODAY,
    val selectedCategory: TaskCategory? = null,
    val focusModeEnabled: Boolean = false,
    val searchQuery: String = "",
    val allTasks: List<TaskItem> = emptyList(),
    val filteredTasks: List<TaskItem> = emptyList(),
    val topFocusTasks: List<TaskItem> = emptyList(),
    val bucketCounts: Map<TaskBucket, Int> = emptyMap(),
    val pendingTotal: Int = 0,
    val overdueTotal: Int = 0,
    val avgPendingProgress: Int = 0,
    val insights: TaskInsights = TaskInsights(0, 0, 0, 0, 0, 0, 100, emptyList()),
    val settings: AppSettings = AppSettings(),
    val editingTask: TaskItem? = null,
    val isAddSheetOpen: Boolean = false,
    val followUpTaskId: Long? = null,
    val isWidgetSheetOpen: Boolean = false,
    val isInsightsSheetOpen: Boolean = false,
    val toastMessage: String? = null
) {
    val activeFollowUpTask: TaskItem?
        get() = followUpTaskId?.let { id -> allTasks.firstOrNull { it.id == id } }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TaskRepository.getInstance(application)

    private val selectedBucket = MutableStateFlow(TaskBucket.OVERDUE)
    private val selectedCategory = MutableStateFlow<TaskCategory?>(null)
    private val focusModeEnabled = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val isAddSheetOpen = MutableStateFlow(false)
    private val editingTask = MutableStateFlow<TaskItem?>(null)
    private val followUpTaskId = MutableStateFlow<Long?>(null)
    private val isWidgetSheetOpen = MutableStateFlow(false)
    private val isInsightsSheetOpen = MutableStateFlow(false)
    private val toastMessage = MutableStateFlow<String?>(null)
    private var initialTabPicked = false

    private data class FilterInputs(
        val tasks: List<TaskItem>,
        val bucket: TaskBucket,
        val category: TaskCategory?,
        val focusMode: Boolean,
        val query: String
    )

    private data class ModalInputs(
        val addOpen: Boolean,
        val editTarget: TaskItem?,
        val followUpId: Long?,
        val widgetOpen: Boolean,
        val insightsOpen: Boolean
    )

    private data class MetaInputs(
        val settings: AppSettings,
        val message: String?
    )

    val uiState: StateFlow<HomeUiState> = combine(
        combine(repository.tasks, selectedBucket, selectedCategory, focusModeEnabled, searchQuery, ::FilterInputs),
        combine(isAddSheetOpen, editingTask, followUpTaskId, isWidgetSheetOpen, isInsightsSheetOpen, ::ModalInputs),
        combine(repository.settings, toastMessage, ::MetaInputs)
    ) { filter, modals, meta ->
        val tasks = filter.tasks
        val now = System.currentTimeMillis()
        val counts = TaskBucket.entries.associateWith { target ->
            tasks.count { TaskDateHelper.computeBucket(it, now) == target }
        }
        val pending = tasks.filter { !it.isCompleted }
        val avgProgress = if (pending.isEmpty()) 100 else pending.map { it.progressPercent }.average().toInt()
        val insights = TaskDateHelper.computeInsights(tasks, now)
        val topFocus = pending
            .sortedByDescending { TaskDateHelper.computeUrgencyScore(it, now) }
            .take(3)

        val baseList = if (filter.focusMode) {
            topFocus
        } else {
            tasks
                .filter { TaskDateHelper.computeBucket(it, now) == filter.bucket }
                .filter { filter.category == null || it.category == filter.category }
                .filter {
                    if (filter.query.isBlank()) true
                    else it.title.contains(filter.query, ignoreCase = true) ||
                        it.description.contains(filter.query, ignoreCase = true) ||
                        it.category.labelHinglish.contains(filter.query, ignoreCase = true)
                }
                .sortedWith(
                    when (filter.bucket) {
                        TaskBucket.COMPLETED -> compareByDescending<TaskItem> { it.completedAtMillis ?: it.updatedAtMillis }
                        else -> compareBy<TaskItem> { it.deadlineMillis }.thenByDescending { it.priority.value }
                    }
                )
        }

        HomeUiState(
            selectedBucket = filter.bucket,
            selectedCategory = filter.category,
            focusModeEnabled = filter.focusMode,
            searchQuery = filter.query,
            allTasks = tasks,
            filteredTasks = baseList,
            topFocusTasks = topFocus,
            bucketCounts = counts,
            pendingTotal = pending.size,
            overdueTotal = counts[TaskBucket.OVERDUE] ?: 0,
            avgPendingProgress = avgProgress,
            insights = insights,
            settings = meta.settings,
            editingTask = modals.editTarget,
            isAddSheetOpen = modals.addOpen,
            followUpTaskId = modals.followUpId,
            isWidgetSheetOpen = modals.widgetOpen,
            isInsightsSheetOpen = modals.insightsOpen,
            toastMessage = meta.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            repository.refresh()
            if (!initialTabPicked) {
                initialTabPicked = true
                val now = System.currentTimeMillis()
                val all = repository.tasks.value
                val hasOverdue = all.any { TaskDateHelper.computeBucket(it, now) == TaskBucket.OVERDUE }
                selectedBucket.value = if (hasOverdue) TaskBucket.OVERDUE else TaskBucket.TODAY
            }
        }
    }

    fun selectBucket(bucket: TaskBucket) {
        focusModeEnabled.value = false
        selectedBucket.value = bucket
    }

    fun selectCategory(category: TaskCategory?) {
        focusModeEnabled.value = false
        selectedCategory.value = if (selectedCategory.value == category) null else category
    }

    fun toggleFocusMode() {
        focusModeEnabled.value = !focusModeEnabled.value
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun refreshTasks() {
        viewModelScope.launch { repository.refresh() }
    }

    fun openAddTask() {
        editingTask.value = null
        isAddSheetOpen.value = true
    }

    fun openEditTask(task: TaskItem) {
        editingTask.value = task
        isAddSheetOpen.value = true
    }

    fun closeAddEditSheet() {
        isAddSheetOpen.value = false
        editingTask.value = null
    }

    fun openFollowUp(taskId: Long) {
        viewModelScope.launch {
            repository.refresh()
            followUpTaskId.value = taskId
        }
    }

    fun closeFollowUp() {
        followUpTaskId.value = null
    }

    fun openWidgetSheet() {
        isWidgetSheetOpen.value = true
    }

    fun closeWidgetSheet() {
        isWidgetSheetOpen.value = false
    }

    fun openInsightsSheet() {
        isInsightsSheetOpen.value = true
    }

    fun closeInsightsSheet() {
        isInsightsSheetOpen.value = false
    }

    fun clearToast() {
        toastMessage.value = null
    }

    fun saveSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            repository.saveSettings(newSettings)
            toastMessage.value = if (newSettings.morningSummaryEnabled) {
                "Morning summary ${newSettings.formatMorningTime()} pe set ho gaya!"
            } else {
                "Settings save ho gayi!"
            }
        }
    }

    fun saveTask(task: TaskItem, subtasks: List<Subtask>) {
        viewModelScope.launch {
            val isNew = task.id <= 0L
            repository.saveTask(task, subtasks)
            val targetBucket = TaskDateHelper.computeBucket(task)
            if (isNew) {
                focusModeEnabled.value = false
                selectedBucket.value = targetBucket
                toastMessage.value = "Task save ho gaya! Reminder & follow-up set hai."
            } else {
                toastMessage.value = "Task update ho gaya!"
            }
            closeAddEditSheet()
        }
    }

    fun recordFollowUp(taskId: Long, progress: Int, note: String, markComplete: Boolean) {
        viewModelScope.launch {
            val (updated, nextCycle) = repository.recordFollowUp(taskId, progress, note, markComplete)
            if (updated != null) {
                toastMessage.value = when {
                    updated.isCompleted && nextCycle != null ->
                        "Done! Agla ${updated.repeatRule.labelHinglish} cycle auto-ban gaya ↻"
                    updated.isCompleted ->
                        "Shaandar! '${updated.title}' complete ho gaya 🎉"
                    else ->
                        "Progress ${updated.progressPercent}% save ho gaya! Agla follow-up set hai."
                }
            }
            closeFollowUp()
        }
    }

    fun quickComplete(task: TaskItem) {
        viewModelScope.launch {
            val (_, nextCycle) = repository.recordFollowUp(
                taskId = task.id,
                newProgress = 100,
                note = "Done mark kiya",
                markComplete = true
            )
            NotificationHelper.dismissNotification(getApplication(), task.id)
            toastMessage.value = if (nextCycle != null && task.repeatRule != RepeatRule.NONE) {
                "'${task.title}' Done! Agla ${task.repeatRule.shortLabel} cycle ready ↻"
            } else {
                "'${task.title}' Ho Gaya! ✅"
            }
        }
    }

    fun quickPlus25(task: TaskItem) {
        viewModelScope.launch {
            val (updated, nextCycle) = repository.quickAddProgress(task.id, 25)
            if (updated != null) {
                toastMessage.value = when {
                    updated.isCompleted && nextCycle != null ->
                        "'${updated.title}' 100% done! Next repeat task scheduled ↻"
                    updated.isCompleted ->
                        "'${updated.title}' 100% complete! 🎉"
                    else ->
                        "${updated.progressPercent}% progress save hua"
                }
            }
        }
    }

    fun addFocusMinutes(taskId: Long, minutes: Int) {
        viewModelScope.launch {
            repository.addFocusMinutes(taskId, minutes)
            toastMessage.value = "$minutes min focus session log ho gaya! ⏱"
        }
    }

    fun toggleSubtask(taskId: Long, subtaskId: Long, isDone: Boolean) {
        viewModelScope.launch {
            repository.toggleSubtask(taskId, subtaskId, isDone)
        }
    }

    fun snoozeFollowUp(taskId: Long, minutes: Long = 60) {
        viewModelScope.launch {
            repository.snoozeFollowUp(taskId, minutes)
            NotificationHelper.dismissNotification(getApplication(), taskId)
            toastMessage.value = "1 ghante baad phir poochhenge (Quiet Hours ke hisaab se)!"
            closeFollowUp()
        }
    }

    fun reopenTask(task: TaskItem) {
        viewModelScope.launch {
            repository.reopenTask(task.id)
            toastMessage.value = "Task wapas active list me aa gaya!"
        }
    }

    fun deleteTask(task: TaskItem) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
            NotificationHelper.dismissNotification(getApplication(), task.id)
            if (followUpTaskId.value == task.id) closeFollowUp()
            toastMessage.value = "Task delete ho gaya"
        }
    }

    fun sendTestNotification() {
        val sample = uiState.value.allTasks.firstOrNull { !it.isCompleted }
        if (sample == null) {
            toastMessage.value = "Test karne ke liye pehle koi pending task add karo"
            return
        }
        NotificationHelper.showReminderNotification(getApplication(), sample, isFollowUp = true)
        toastMessage.value = "Follow-up notification bheja gaya!"
    }

    fun sendTestMorningSummary() {
        NotificationHelper.showMorningSummaryNotification(getApplication(), uiState.value.allTasks)
        toastMessage.value = "Subah ka summary notification bheja gaya!"
    }

    suspend fun exportBackupJson(): String = repository.exportJson()

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            runCatching { repository.importJson(jsonText) }
                .onSuccess { count ->
                    toastMessage.value = "$count tasks successfully restore ho gaye! ✅"
                }
                .onFailure {
                    toastMessage.value = "Backup JSON invalid hai — dubara check karo."
                }
        }
    }
}
