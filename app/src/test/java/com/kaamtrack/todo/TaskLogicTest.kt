package com.kaamtrack.todo

import com.kaamtrack.todo.data.AppSettings
import com.kaamtrack.todo.data.FollowUpInterval
import com.kaamtrack.todo.data.RepeatRule
import com.kaamtrack.todo.data.Subtask
import com.kaamtrack.todo.data.TaskBucket
import com.kaamtrack.todo.data.TaskCategory
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskItem
import com.kaamtrack.todo.data.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class TaskLogicTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val now = LocalDateTime.of(2026, 12, 29, 10, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun oldIncompleteTaskStaysInPuraneBucket() {
        val twoDaysAgo = LocalDateTime.of(2026, 12, 27, 18, 0).atZone(zone).toInstant().toEpochMilli()
        val task = TaskItem(id = 1, title = "Old task", deadlineMillis = twoDaysAgo, isCompleted = false)

        assertEquals(TaskBucket.OVERDUE, TaskDateHelper.computeBucket(task, now, zone))
        assertEquals(2L, TaskDateHelper.overdueDays(task.deadlineMillis, now, zone))
        assertEquals("2 din purana", TaskDateHelper.formatDeadlineBadge(task, now, zone))
        assertEquals("2d purana", TaskDateHelper.formatShortWidgetDue(task, now, zone))
    }

    @Test
    fun missedTodayDeadlineMovesToPuraneBucket() {
        val earlierToday = LocalDateTime.of(2026, 12, 29, 8, 30).atZone(zone).toInstant().toEpochMilli()
        val task = TaskItem(id = 2, title = "Morning call", deadlineMillis = earlierToday, isCompleted = false)

        assertEquals(TaskBucket.OVERDUE, TaskDateHelper.computeBucket(task, now, zone))
        assertEquals("Time nikal gaya", TaskDateHelper.formatShortWidgetDue(task, now, zone))
    }

    @Test
    fun futureTodayTaskGoesToAajBucket() {
        val laterToday = LocalDateTime.of(2026, 12, 29, 18, 30).atZone(zone).toInstant().toEpochMilli()
        val task = TaskItem(id = 3, title = "Report", deadlineMillis = laterToday, isCompleted = false)

        assertEquals(TaskBucket.TODAY, TaskDateHelper.computeBucket(task, now, zone))
    }

    @Test
    fun tomorrowTaskGoesToAaneWaleBucket() {
        val tomorrow = LocalDateTime.of(2026, 12, 30, 11, 0).atZone(zone).toInstant().toEpochMilli()
        val task = TaskItem(id = 4, title = "Tomorrow task", deadlineMillis = tomorrow, isCompleted = false)

        assertEquals(TaskBucket.UPCOMING, TaskDateHelper.computeBucket(task, now, zone))
    }

    @Test
    fun completedTaskGoesToHoGayaRegardlessOfOldDeadline() {
        val lastWeek = LocalDateTime.of(2026, 12, 20, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val task = TaskItem(
            id = 5,
            title = "Bill paid",
            deadlineMillis = lastWeek,
            progressPercent = 100,
            isCompleted = true,
            completedAtMillis = now
        )

        assertEquals(TaskBucket.COMPLETED, TaskDateHelper.computeBucket(task, now, zone))
    }

    @Test
    fun subtaskProgressCalculationIsAccurate() {
        assertNull(TaskDateHelper.calculateProgressFromSubtasks(emptyList()))
        val subs = listOf(
            Subtask(title = "A", isDone = true),
            Subtask(title = "B", isDone = true),
            Subtask(title = "C", isDone = false),
            Subtask(title = "D", isDone = false)
        )
        assertEquals(50, TaskDateHelper.calculateProgressFromSubtasks(subs))
    }

    @Test
    fun followUpIntervalCalculationWorks() {
        assertNull(TaskDateHelper.calculateNextFollowUpMillis(FollowUpInterval.OFF, now))
        assertEquals(
            now + 120 * 60_000L,
            TaskDateHelper.calculateNextFollowUpMillis(FollowUpInterval.HOURLY_2, now)
        )
        assertEquals(
            now + 1440 * 60_000L,
            TaskDateHelper.calculateNextFollowUpMillis(FollowUpInterval.DAILY, now)
        )
    }

    @Test
    fun quietHoursShiftOvernightNotificationsToMorning() {
        val settings = AppSettings(
            quietHoursEnabled = true,
            quietStartHour = 22,
            quietStartMinute = 30,
            quietEndHour = 7,
            quietEndMinute = 30
        )
        val lateNight = LocalDateTime.of(2026, 12, 29, 23, 45).atZone(zone).toInstant().toEpochMilli()
        val shifted = TaskDateHelper.adjustForQuietHours(lateNight, settings, zone)
        val shiftedZdt = Instant.ofEpochMilli(shifted).atZone(zone)
        assertEquals(30, shiftedZdt.dayOfMonth)
        assertEquals(7, shiftedZdt.hour)
        assertEquals(30, shiftedZdt.minute)

        val afternoon = LocalDateTime.of(2026, 12, 29, 14, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(afternoon, TaskDateHelper.adjustForQuietHours(afternoon, settings, zone))
    }

    @Test
    fun morningSummarySchedulesForTomorrowWhenTimePassed() {
        val settings = AppSettings(morningSummaryEnabled = true, morningSummaryHour = 8, morningSummaryMinute = 30)
        val next = TaskDateHelper.nextMorningSummaryMillis(settings, now, zone)
        val nextZdt = Instant.ofEpochMilli(next).atZone(zone)
        assertEquals(30, nextZdt.dayOfMonth)
        assertEquals(8, nextZdt.hour)
        assertEquals(30, nextZdt.minute)
    }

    @Test
    fun weekdaysRecurrenceSkipsWeekend() {
        // Friday 2027-01-01 09:00
        val friday = LocalDateTime.of(2027, 1, 1, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val next = TaskDateHelper.nextRecurrenceDeadlineMillis(friday, RepeatRule.WEEKDAYS, friday, zone)!!
        val nextZdt = Instant.ofEpochMilli(next).atZone(zone)
        assertEquals(DayOfWeek.MONDAY, nextZdt.dayOfWeek)
    }

    @Test
    fun urgencyScorePrioritizesOverdueHighPriorityTasks() {
        val overdueHigh = TaskItem(
            id = 10,
            title = "Urgent Old",
            priority = TaskPriority.HIGH,
            deadlineMillis = now - 2 * 86_400_000L,
            progressPercent = 20
        )
        val upcomingLow = TaskItem(
            id = 11,
            title = "Later Low",
            priority = TaskPriority.LOW,
            deadlineMillis = now + 2 * 86_400_000L,
            progressPercent = 50
        )
        assertTrue(
            TaskDateHelper.computeUrgencyScore(overdueHigh, now, zone) >
                TaskDateHelper.computeUrgencyScore(upcomingLow, now, zone)
        )
    }

    @Test
    fun streakAndInsightsAggregateCorrectly() {
        val tasks = listOf(
            TaskItem(
                id = 1,
                title = "Done today",
                category = TaskCategory.FINANCE,
                deadlineMillis = now + 3_600_000L,
                isCompleted = true,
                completedAtMillis = now,
                focusMinutes = 25
            ),
            TaskItem(
                id = 2,
                title = "Done yesterday",
                category = TaskCategory.WORK,
                deadlineMillis = now - 86_400_000L,
                isCompleted = true,
                completedAtMillis = now - 86_400_000L,
                focusMinutes = 30
            ),
            TaskItem(
                id = 3,
                title = "Pending overdue",
                category = TaskCategory.FINANCE,
                deadlineMillis = now - 2 * 86_400_000L,
                progressPercent = 40,
                focusMinutes = 15
            )
        )
        val insights = TaskDateHelper.computeInsights(tasks, now, zone)
        assertEquals(2, insights.currentStreakDays)
        assertEquals(2, insights.completedTotal)
        assertEquals(1, insights.pendingTotal)
        assertEquals(1, insights.overdueTotal)
        assertEquals(70, insights.totalFocusMinutes)
        assertEquals(100, insights.onTimeRatePercent)
    }
}
