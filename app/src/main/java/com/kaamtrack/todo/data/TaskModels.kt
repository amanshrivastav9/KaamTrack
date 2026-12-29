package com.kaamtrack.todo.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class TaskPriority(val value: Int, val labelHinglish: String) {
    HIGH(3, "Zaroori"),
    MEDIUM(2, "Normal"),
    LOW(1, "Kam");

    companion object {
        fun fromValue(v: Int): TaskPriority = entries.firstOrNull { it.value == v } ?: MEDIUM
    }
}

enum class TaskCategory(val key: String, val labelHinglish: String, val emoji: String, val colorHex: Long) {
    WORK("WORK", "Kaam", "💼", 0xFF0F766E),
    PERSONAL("PERSONAL", "Personal", "🙂", 0xFF2563EB),
    FINANCE("FINANCE", "Paisa / Bills", "💰", 0xFFB45309),
    HEALTH("HEALTH", "Health", "💪", 0xFF15803D),
    STUDY("STUDY", "Padhai", "📚", 0xFF7C3AED),
    HOME("HOME", "Ghar", "🏠", 0xFFDB2777),
    SHOPPING("SHOPPING", "Shopping", "🛒", 0xFF0284C7);

    companion object {
        fun fromKey(key: String?): TaskCategory =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: WORK
    }
}

enum class RepeatRule(val key: String, val labelHinglish: String, val shortLabel: String) {
    NONE("NONE", "Ek baar", ""),
    DAILY("DAILY", "Roz (Daily)", "Roz"),
    WEEKDAYS("WEEKDAYS", "Mon–Fri", "Weekdays"),
    WEEKLY("WEEKLY", "Har Hafte", "Weekly"),
    MONTHLY("MONTHLY", "Har Mahine", "Monthly");

    companion object {
        fun fromKey(key: String?): RepeatRule =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NONE
    }
}

enum class FollowUpInterval(val minutes: Long, val labelHinglish: String, val shortLabel: String) {
    OFF(0, "Band", "Off"),
    HOURLY_1(60, "Har 1 ghante", "1h"),
    HOURLY_2(120, "Har 2 ghante", "2h"),
    HOURLY_4(240, "Har 4 ghante", "4h"),
    DAILY(1440, "Roz (Daily)", "Roz");

    companion object {
        fun fromMinutes(minutes: Long): FollowUpInterval =
            entries.firstOrNull { it.minutes == minutes } ?: OFF
    }
}

enum class TaskBucket(val labelHinglish: String) {
    OVERDUE("Purane"),
    TODAY("Aaj"),
    UPCOMING("Aane Wale"),
    COMPLETED("Ho Gaya")
}

data class Subtask(
    val id: Long = 0,
    val taskId: Long = 0,
    val title: String,
    val isDone: Boolean = false
)

data class FollowUpLog(
    val id: Long = 0,
    val taskId: Long = 0,
    val progressPercent: Int,
    val note: String,
    val createdAtMillis: Long
)

data class TaskItem(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: TaskCategory = TaskCategory.WORK,
    val repeatRule: RepeatRule = RepeatRule.NONE,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val deadlineMillis: Long,
    val reminderEnabled: Boolean = true,
    val reminderLeadMinutes: Long = 30,
    val followUpInterval: FollowUpInterval = FollowUpInterval.HOURLY_2,
    val progressPercent: Int = 0,
    val focusMinutes: Int = 0,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null,
    val lastFollowUpAtMillis: Long? = null,
    val nextFollowUpAtMillis: Long? = null,
    val subtasks: List<Subtask> = emptyList(),
    val logs: List<FollowUpLog> = emptyList()
)

data class AppSettings(
    val morningSummaryEnabled: Boolean = true,
    val morningSummaryHour: Int = 8,
    val morningSummaryMinute: Int = 30,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 30,
    val quietEndHour: Int = 7,
    val quietEndMinute: Int = 30
) {
    fun formatMorningTime(): String {
        val formatter = DateTimeFormatter.ofPattern("h:mm a")
        return LocalTime.of(morningSummaryHour.coerceIn(0, 23), morningSummaryMinute.coerceIn(0, 59))
            .format(formatter)
    }

    fun formatQuietRange(): String {
        val formatter = DateTimeFormatter.ofPattern("h:mm a")
        val start = LocalTime.of(quietStartHour.coerceIn(0, 23), quietStartMinute.coerceIn(0, 59))
        val end = LocalTime.of(quietEndHour.coerceIn(0, 23), quietEndMinute.coerceIn(0, 59))
        return "${start.format(formatter)} – ${end.format(formatter)}"
    }
}

data class CategoryBreakdown(
    val category: TaskCategory,
    val totalPending: Int,
    val overdueCount: Int,
    val completedCount: Int
)

data class TaskInsights(
    val completedTotal: Int,
    val pendingTotal: Int,
    val overdueTotal: Int,
    val totalFocusMinutes: Int,
    val currentStreakDays: Int,
    val onTimeRatePercent: Int,
    val avgPendingProgress: Int,
    val categoryBreakdowns: List<CategoryBreakdown>
)

object TaskDateHelper {
    private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM, h:mm a")
    private val dateOnlyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")
    private val timeOnlyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

    fun computeBucket(
        task: TaskItem,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TaskBucket {
        if (task.isCompleted) return TaskBucket.COMPLETED
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val deadlineDate = Instant.ofEpochMilli(task.deadlineMillis).atZone(zoneId).toLocalDate()

        return when {
            deadlineDate.isBefore(today) -> TaskBucket.OVERDUE
            task.deadlineMillis < nowMillis -> TaskBucket.OVERDUE
            deadlineDate.isEqual(today) -> TaskBucket.TODAY
            else -> TaskBucket.UPCOMING
        }
    }

    fun overdueDays(
        deadlineMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (deadlineMillis >= nowMillis) return 0
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val deadlineDate = Instant.ofEpochMilli(deadlineMillis).atZone(zoneId).toLocalDate()
        val dayDiff = ChronoUnit.DAYS.between(deadlineDate, today)
        return if (dayDiff > 0) dayDiff else 0
    }

    fun formatDeadlineBadge(
        task: TaskItem,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (task.isCompleted) {
            val doneAt = task.completedAtMillis ?: task.updatedAtMillis
            return "Ho gaya • ${formatDateTime(doneAt, zoneId)}"
        }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val deadlineZdt = Instant.ofEpochMilli(task.deadlineMillis).atZone(zoneId)
        val deadlineDate = deadlineZdt.toLocalDate()
        val timeText = deadlineZdt.format(timeOnlyFormatter)

        return when {
            deadlineDate.isBefore(today) -> {
                val days = ChronoUnit.DAYS.between(deadlineDate, today)
                if (days == 1L) "Kal se pending ($timeText)" else "$days din purana"
            }
            task.deadlineMillis < nowMillis -> "Aaj missed ($timeText)"
            deadlineDate.isEqual(today) -> "Aaj, $timeText"
            deadlineDate.isEqual(today.plusDays(1)) -> "Kal, $timeText"
            else -> deadlineZdt.format(dateTimeFormatter)
        }
    }

    fun formatShortWidgetDue(
        task: TaskItem,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val deadlineZdt = Instant.ofEpochMilli(task.deadlineMillis).atZone(zoneId)
        val deadlineDate = deadlineZdt.toLocalDate()
        return when {
            deadlineDate.isBefore(today) -> {
                val days = ChronoUnit.DAYS.between(deadlineDate, today)
                if (days == 1L) "1d purana" else "${days}d purana"
            }
            task.deadlineMillis < nowMillis -> "Time nikal gaya"
            deadlineDate.isEqual(today) -> "Aaj ${deadlineZdt.format(timeOnlyFormatter)}"
            deadlineDate.isEqual(today.plusDays(1)) -> "Kal ${deadlineZdt.format(timeOnlyFormatter)}"
            else -> deadlineZdt.format(dateOnlyFormatter)
        }
    }

    fun formatDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(millis).atZone(zoneId).format(dateTimeFormatter)
    }

    fun calculateNextFollowUpMillis(
        interval: FollowUpInterval,
        baseTimeMillis: Long = System.currentTimeMillis(),
        settings: AppSettings? = null,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (interval == FollowUpInterval.OFF) return null
        val raw = baseTimeMillis + interval.minutes * 60_000L
        return if (settings != null && settings.quietHoursEnabled) {
            adjustForQuietHours(raw, settings, zoneId)
        } else {
            raw
        }
    }

    /**
     * Shifts any notification falling inside configured quiet/sleep hours
     * to the end of quiet hours so follow-ups never disturb sleep.
     */
    fun adjustForQuietHours(
        targetMillis: Long,
        settings: AppSettings,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (!settings.quietHoursEnabled) return targetMillis
        val zdt = Instant.ofEpochMilli(targetMillis).atZone(zoneId)
        val time = zdt.toLocalTime()
        val start = LocalTime.of(settings.quietStartHour.coerceIn(0, 23), settings.quietStartMinute.coerceIn(0, 59))
        val end = LocalTime.of(settings.quietEndHour.coerceIn(0, 23), settings.quietEndMinute.coerceIn(0, 59))

        val inQuiet = if (start.isAfter(end)) {
            // Overnight range, e.g. 22:30 -> 07:30
            !time.isBefore(start) || time.isBefore(end)
        } else if (start.isBefore(end)) {
            !time.isBefore(start) && time.isBefore(end)
        } else {
            false
        }

        if (!inQuiet) return targetMillis

        val wakeDate = if (start.isAfter(end) && !time.isBefore(start)) {
            zdt.toLocalDate().plusDays(1)
        } else {
            zdt.toLocalDate()
        }
        return LocalDateTime.of(wakeDate, end).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun nextMorningSummaryMillis(
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val targetTime = LocalTime.of(
            settings.morningSummaryHour.coerceIn(0, 23),
            settings.morningSummaryMinute.coerceIn(0, 59)
        )
        var candidate = LocalDateTime.of(nowZdt.toLocalDate(), targetTime).atZone(zoneId)
        if (!candidate.isAfter(nowZdt.plusSeconds(10))) {
            candidate = candidate.plusDays(1)
        }
        return candidate.toInstant().toEpochMilli()
    }

    fun nextRecurrenceDeadlineMillis(
        deadlineMillis: Long,
        repeatRule: RepeatRule,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (repeatRule == RepeatRule.NONE) return null
        var candidate = Instant.ofEpochMilli(deadlineMillis).atZone(zoneId)
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)

        var guard = 0
        do {
            candidate = when (repeatRule) {
                RepeatRule.NONE -> return null
                RepeatRule.DAILY -> candidate.plusDays(1)
                RepeatRule.WEEKDAYS -> {
                    var next = candidate.plusDays(1)
                    while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                        next = next.plusDays(1)
                    }
                    next
                }
                RepeatRule.WEEKLY -> candidate.plusWeeks(1)
                RepeatRule.MONTHLY -> candidate.plusMonths(1)
            }
            guard++
        } while (!candidate.isAfter(nowZdt) && guard < 400)

        return candidate.toInstant().toEpochMilli()
    }

    /**
     * Higher score = more urgent task for "Top 3 Focus Mode".
     */
    fun computeUrgencyScore(
        task: TaskItem,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (task.isCompleted) return -1
        val bucket = computeBucket(task, nowMillis, zoneId)
        val bucketPoints = when (bucket) {
            TaskBucket.OVERDUE -> 100 + (overdueDays(task.deadlineMillis, nowMillis, zoneId).toInt().coerceAtMost(14) * 8)
            TaskBucket.TODAY -> 60
            TaskBucket.UPCOMING -> 20
            TaskBucket.COMPLETED -> 0
        }
        val priorityPoints = task.priority.value * 18
        val remainingRatioPoints = ((100 - task.progressPercent.coerceIn(0, 100)) * 0.25).toInt()
        return bucketPoints + priorityPoints + remainingRatioPoints
    }

    fun calculateReminderTriggerMillis(task: TaskItem): Long? {
        if (task.isCompleted || !task.reminderEnabled) return null
        return task.deadlineMillis - task.reminderLeadMinutes * 60_000L
    }

    fun calculateProgressFromSubtasks(subtasks: List<Subtask>): Int? {
        if (subtasks.isEmpty()) return null
        val done = subtasks.count { it.isDone }
        return ((done * 100.0) / subtasks.size).toInt().coerceIn(0, 100)
    }

    fun computeStreakDays(
        tasks: List<TaskItem>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val completedDays = tasks
            .filter { it.isCompleted && it.completedAtMillis != null }
            .map { Instant.ofEpochMilli(it.completedAtMillis!!).atZone(zoneId).toLocalDate() }
            .toSet()

        if (completedDays.isEmpty()) return 0
        var cursor = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        if (!completedDays.contains(cursor)) {
            cursor = cursor.minusDays(1)
        }
        var streak = 0
        while (completedDays.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun computeInsights(
        tasks: List<TaskItem>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TaskInsights {
        val completed = tasks.filter { it.isCompleted }
        val pending = tasks.filter { !it.isCompleted }
        val overdue = pending.count { computeBucket(it, nowMillis, zoneId) == TaskBucket.OVERDUE }
        val focusTotal = tasks.sumOf { it.focusMinutes }
        val onTime = completed.count { (it.completedAtMillis ?: it.updatedAtMillis) <= it.deadlineMillis }
        val onTimePct = if (completed.isEmpty()) 0 else ((onTime * 100.0) / completed.size).toInt()
        val avgProg = if (pending.isEmpty()) 100 else pending.map { it.progressPercent }.average().toInt()

        val breakdowns = TaskCategory.entries.map { cat ->
            val catTasks = tasks.filter { it.category == cat }
            CategoryBreakdown(
                category = cat,
                totalPending = catTasks.count { !it.isCompleted },
                overdueCount = catTasks.count { computeBucket(it, nowMillis, zoneId) == TaskBucket.OVERDUE },
                completedCount = catTasks.count { it.isCompleted }
            )
        }.filter { it.totalPending > 0 || it.completedCount > 0 }
            .sortedByDescending { it.overdueCount * 10 + it.totalPending }

        return TaskInsights(
            completedTotal = completed.size,
            pendingTotal = pending.size,
            overdueTotal = overdue,
            totalFocusMinutes = focusTotal,
            currentStreakDays = computeStreakDays(tasks, nowMillis, zoneId),
            onTimeRatePercent = onTimePct,
            avgPendingProgress = avgProg,
            categoryBreakdowns = breakdowns
        )
    }

    fun todayEveningMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val now = LocalDateTime.now(zoneId)
        val target = LocalDate.now(zoneId).atTime(19, 0)
        return if (target.isAfter(now)) {
            target.atZone(zoneId).toInstant().toEpochMilli()
        } else {
            now.plusHours(2).atZone(zoneId).toInstant().toEpochMilli()
        }
    }
}
