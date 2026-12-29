package com.kaamtrack.todo.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

class TaskDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_TASKS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE TEXT NOT NULL,
                $COL_DESC TEXT NOT NULL DEFAULT '',
                $COL_CATEGORY TEXT NOT NULL DEFAULT 'WORK',
                $COL_REPEAT_RULE TEXT NOT NULL DEFAULT 'NONE',
                $COL_PRIORITY INTEGER NOT NULL DEFAULT 2,
                $COL_DEADLINE INTEGER NOT NULL,
                $COL_REMINDER_ENABLED INTEGER NOT NULL DEFAULT 1,
                $COL_REMINDER_LEAD INTEGER NOT NULL DEFAULT 30,
                $COL_FOLLOW_UP_MIN INTEGER NOT NULL DEFAULT 120,
                $COL_PROGRESS INTEGER NOT NULL DEFAULT 0,
                $COL_FOCUS_MINUTES INTEGER NOT NULL DEFAULT 0,
                $COL_COMPLETED INTEGER NOT NULL DEFAULT 0,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL,
                $COL_COMPLETED_AT INTEGER,
                $COL_LAST_FOLLOW_UP INTEGER,
                $COL_NEXT_FOLLOW_UP INTEGER
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_SUBTASKS (
                $COL_SUB_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SUB_TASK_ID INTEGER NOT NULL,
                $COL_SUB_TITLE TEXT NOT NULL,
                $COL_SUB_DONE INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY($COL_SUB_TASK_ID) REFERENCES $TABLE_TASKS($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_LOGS (
                $COL_LOG_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_LOG_TASK_ID INTEGER NOT NULL,
                $COL_LOG_PROGRESS INTEGER NOT NULL,
                $COL_LOG_NOTE TEXT NOT NULL DEFAULT '',
                $COL_LOG_CREATED_AT INTEGER NOT NULL,
                FOREIGN KEY($COL_LOG_TASK_ID) REFERENCES $TABLE_TASKS($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        seedStarterTasks(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN $COL_CATEGORY TEXT NOT NULL DEFAULT 'WORK'")
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN $COL_REPEAT_RULE TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL("ALTER TABLE $TABLE_TASKS ADD COLUMN $COL_FOCUS_MINUTES INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun seedStarterTasks(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        // 1. Overdue / Purana task (Finance)
        val twoDaysAgo = today.minusDays(2).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
        val task1Id = insertTaskRow(
            db = db,
            title = "Monthly Expense Sheet Banana",
            description = "Pichle mahine ke saare bills aur UPI entries jodkar final sheet ready karni hai.",
            category = TaskCategory.FINANCE,
            repeatRule = RepeatRule.MONTHLY,
            priority = TaskPriority.HIGH,
            deadlineMillis = twoDaysAgo,
            reminderEnabled = true,
            reminderLeadMinutes = 30,
            followUpInterval = FollowUpInterval.HOURLY_4,
            progressPercent = 40,
            focusMinutes = 25,
            isCompleted = false,
            createdAtMillis = now - 3 * 86_400_000L,
            updatedAtMillis = now - 8 * 3_600_000L,
            completedAtMillis = null,
            lastFollowUpAtMillis = now - 8 * 3_600_000L,
            nextFollowUpAtMillis = now + 2 * 3_600_000L
        )
        insertSubtaskRow(db, task1Id, "Bank statement download karo", true)
        insertSubtaskRow(db, task1Id, "Rent aur bills enter karo", true)
        insertSubtaskRow(db, task1Id, "UPI misc expenses add karo", false)
        insertSubtaskRow(db, task1Id, "Total check karke save karo", false)
        insertLogRow(db, task1Id, 20, "Statement download kar liya", now - 28 * 3_600_000L)
        insertLogRow(db, task1Id, 40, "Fixed bills add ho gaye, UPI entries baaki hain", now - 8 * 3_600_000L)

        // 2. Today task (Work)
        val todayDeadline = today.atTime(21, 0).atZone(zone).toInstant().toEpochMilli()
        val task2Id = insertTaskRow(
            db = db,
            title = "Project Presentation Ready Karna",
            description = "Kal morning meeting ke liye slides aur demo points final karo.",
            category = TaskCategory.WORK,
            repeatRule = RepeatRule.NONE,
            priority = TaskPriority.HIGH,
            deadlineMillis = if (todayDeadline > now) todayDeadline else now + 3 * 3_600_000L,
            reminderEnabled = true,
            reminderLeadMinutes = 60,
            followUpInterval = FollowUpInterval.HOURLY_2,
            progressPercent = 50,
            focusMinutes = 50,
            isCompleted = false,
            createdAtMillis = now - 10 * 3_600_000L,
            updatedAtMillis = now - 2 * 3_600_000L,
            completedAtMillis = null,
            lastFollowUpAtMillis = now - 2 * 3_600_000L,
            nextFollowUpAtMillis = now + 2 * 3_600_000L
        )
        insertSubtaskRow(db, task2Id, "Outline final karo", true)
        insertSubtaskRow(db, task2Id, "Stats aur charts daalo", false)
        insertLogRow(db, task2Id, 50, "Structure aur intro slides done", now - 2 * 3_600_000L)

        // 3. Today recurring Health task
        val workoutDeadline = today.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        insertTaskRow(
            db = db,
            title = "30 Min Walk / Workout",
            description = "Shaam ko walk aur stretching routine.",
            category = TaskCategory.HEALTH,
            repeatRule = RepeatRule.DAILY,
            priority = TaskPriority.MEDIUM,
            deadlineMillis = if (workoutDeadline > now) workoutDeadline else now + 4 * 3_600_000L,
            reminderEnabled = true,
            reminderLeadMinutes = 15,
            followUpInterval = FollowUpInterval.DAILY,
            progressPercent = 0,
            focusMinutes = 0,
            isCompleted = false,
            createdAtMillis = now - 2 * 3_600_000L,
            updatedAtMillis = now - 2 * 3_600_000L,
            completedAtMillis = null,
            lastFollowUpAtMillis = null,
            nextFollowUpAtMillis = now + 3 * 3_600_000L
        )

        // 4. Upcoming task (Personal)
        val threeDaysLater = today.plusDays(3).atTime(11, 0).atZone(zone).toInstant().toEpochMilli()
        insertTaskRow(
            db = db,
            title = "Bike Service Book Karna",
            description = "Engine oil change aur brake check karwana hai.",
            category = TaskCategory.PERSONAL,
            repeatRule = RepeatRule.NONE,
            priority = TaskPriority.MEDIUM,
            deadlineMillis = threeDaysLater,
            reminderEnabled = true,
            reminderLeadMinutes = 60,
            followUpInterval = FollowUpInterval.DAILY,
            progressPercent = 0,
            focusMinutes = 0,
            isCompleted = false,
            createdAtMillis = now - 3_600_000L,
            updatedAtMillis = now - 3_600_000L,
            completedAtMillis = null,
            lastFollowUpAtMillis = null,
            nextFollowUpAtMillis = now + 24 * 3_600_000L
        )

        // 5. Completed task (Finance)
        val yesterday = today.minusDays(1).atTime(17, 0).atZone(zone).toInstant().toEpochMilli()
        val task5Id = insertTaskRow(
            db = db,
            title = "Wi-Fi Bill Pay Karna",
            description = "Monthly broadband recharge.",
            category = TaskCategory.FINANCE,
            repeatRule = RepeatRule.MONTHLY,
            priority = TaskPriority.LOW,
            deadlineMillis = yesterday,
            reminderEnabled = false,
            reminderLeadMinutes = 0,
            followUpInterval = FollowUpInterval.OFF,
            progressPercent = 100,
            focusMinutes = 10,
            isCompleted = true,
            createdAtMillis = now - 2 * 86_400_000L,
            updatedAtMillis = now - 16 * 3_600_000L,
            completedAtMillis = now - 16 * 3_600_000L,
            lastFollowUpAtMillis = now - 16 * 3_600_000L,
            nextFollowUpAtMillis = null
        )
        insertLogRow(db, task5Id, 100, "Online payment complete!", now - 16 * 3_600_000L)
    }

    private fun insertTaskRow(
        db: SQLiteDatabase,
        title: String,
        description: String,
        category: TaskCategory,
        repeatRule: RepeatRule,
        priority: TaskPriority,
        deadlineMillis: Long,
        reminderEnabled: Boolean,
        reminderLeadMinutes: Long,
        followUpInterval: FollowUpInterval,
        progressPercent: Int,
        focusMinutes: Int,
        isCompleted: Boolean,
        createdAtMillis: Long,
        updatedAtMillis: Long,
        completedAtMillis: Long?,
        lastFollowUpAtMillis: Long?,
        nextFollowUpAtMillis: Long?
    ): Long {
        val values = ContentValues().apply {
            put(COL_TITLE, title)
            put(COL_DESC, description)
            put(COL_CATEGORY, category.key)
            put(COL_REPEAT_RULE, repeatRule.key)
            put(COL_PRIORITY, priority.value)
            put(COL_DEADLINE, deadlineMillis)
            put(COL_REMINDER_ENABLED, if (reminderEnabled) 1 else 0)
            put(COL_REMINDER_LEAD, reminderLeadMinutes)
            put(COL_FOLLOW_UP_MIN, followUpInterval.minutes)
            put(COL_PROGRESS, progressPercent.coerceIn(0, 100))
            put(COL_FOCUS_MINUTES, focusMinutes.coerceAtLeast(0))
            put(COL_COMPLETED, if (isCompleted) 1 else 0)
            put(COL_CREATED_AT, createdAtMillis)
            put(COL_UPDATED_AT, updatedAtMillis)
            if (completedAtMillis != null) put(COL_COMPLETED_AT, completedAtMillis) else putNull(COL_COMPLETED_AT)
            if (lastFollowUpAtMillis != null) put(COL_LAST_FOLLOW_UP, lastFollowUpAtMillis) else putNull(COL_LAST_FOLLOW_UP)
            if (nextFollowUpAtMillis != null) put(COL_NEXT_FOLLOW_UP, nextFollowUpAtMillis) else putNull(COL_NEXT_FOLLOW_UP)
        }
        return db.insert(TABLE_TASKS, null, values)
    }

    private fun insertSubtaskRow(db: SQLiteDatabase, taskId: Long, title: String, isDone: Boolean) {
        val values = ContentValues().apply {
            put(COL_SUB_TASK_ID, taskId)
            put(COL_SUB_TITLE, title)
            put(COL_SUB_DONE, if (isDone) 1 else 0)
        }
        db.insert(TABLE_SUBTASKS, null, values)
    }

    private fun insertLogRow(
        db: SQLiteDatabase,
        taskId: Long,
        progress: Int,
        note: String,
        createdAt: Long
    ) {
        val values = ContentValues().apply {
            put(COL_LOG_TASK_ID, taskId)
            put(COL_LOG_PROGRESS, progress.coerceIn(0, 100))
            put(COL_LOG_NOTE, note)
            put(COL_LOG_CREATED_AT, createdAt)
        }
        db.insert(TABLE_LOGS, null, values)
    }

    fun readAllTasksSync(): List<TaskItem> {
        val db = readableDatabase
        val subtasksMap = mutableMapOf<Long, MutableList<Subtask>>()
        db.rawQuery(
            "SELECT $COL_SUB_ID, $COL_SUB_TASK_ID, $COL_SUB_TITLE, $COL_SUB_DONE FROM $TABLE_SUBTASKS ORDER BY $COL_SUB_ID ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val sub = Subtask(
                    id = cursor.getLong(0),
                    taskId = cursor.getLong(1),
                    title = cursor.getString(2),
                    isDone = cursor.getInt(3) == 1
                )
                subtasksMap.getOrPut(sub.taskId) { mutableListOf() }.add(sub)
            }
        }

        val logsMap = mutableMapOf<Long, MutableList<FollowUpLog>>()
        db.rawQuery(
            "SELECT $COL_LOG_ID, $COL_LOG_TASK_ID, $COL_LOG_PROGRESS, $COL_LOG_NOTE, $COL_LOG_CREATED_AT FROM $TABLE_LOGS ORDER BY $COL_LOG_CREATED_AT DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val log = FollowUpLog(
                    id = cursor.getLong(0),
                    taskId = cursor.getLong(1),
                    progressPercent = cursor.getInt(2),
                    note = cursor.getString(3),
                    createdAtMillis = cursor.getLong(4)
                )
                logsMap.getOrPut(log.taskId) { mutableListOf() }.add(log)
            }
        }

        val result = mutableListOf<TaskItem>()
        db.rawQuery(
            """
            SELECT $COL_ID, $COL_TITLE, $COL_DESC, $COL_CATEGORY, $COL_REPEAT_RULE,
                   $COL_PRIORITY, $COL_DEADLINE, $COL_REMINDER_ENABLED, $COL_REMINDER_LEAD,
                   $COL_FOLLOW_UP_MIN, $COL_PROGRESS, $COL_FOCUS_MINUTES, $COL_COMPLETED,
                   $COL_CREATED_AT, $COL_UPDATED_AT, $COL_COMPLETED_AT, $COL_LAST_FOLLOW_UP,
                   $COL_NEXT_FOLLOW_UP
            FROM $TABLE_TASKS
            ORDER BY $COL_COMPLETED ASC, $COL_DEADLINE ASC, $COL_PRIORITY DESC
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                result.add(
                    TaskItem(
                        id = id,
                        title = c.getString(1),
                        description = c.getString(2),
                        category = TaskCategory.fromKey(c.getString(3)),
                        repeatRule = RepeatRule.fromKey(c.getString(4)),
                        priority = TaskPriority.fromValue(c.getInt(5)),
                        deadlineMillis = c.getLong(6),
                        reminderEnabled = c.getInt(7) == 1,
                        reminderLeadMinutes = c.getLong(8),
                        followUpInterval = FollowUpInterval.fromMinutes(c.getLong(9)),
                        progressPercent = c.getInt(10),
                        focusMinutes = c.getInt(11),
                        isCompleted = c.getInt(12) == 1,
                        createdAtMillis = c.getLong(13),
                        updatedAtMillis = c.getLong(14),
                        completedAtMillis = if (c.isNull(15)) null else c.getLong(15),
                        lastFollowUpAtMillis = if (c.isNull(16)) null else c.getLong(16),
                        nextFollowUpAtMillis = if (c.isNull(17)) null else c.getLong(17),
                        subtasks = subtasksMap[id].orEmpty(),
                        logs = logsMap[id].orEmpty()
                    )
                )
            }
        }
        return result
    }

    fun readTaskByIdSync(taskId: Long): TaskItem? {
        return readAllTasksSync().firstOrNull { it.id == taskId }
    }

    fun saveTaskSync(task: TaskItem, subtaskTitles: List<Subtask>? = null, settings: AppSettings? = null): Long {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        val nextFollowUp = if (task.isCompleted) {
            null
        } else {
            task.nextFollowUpAtMillis ?: TaskDateHelper.calculateNextFollowUpMillis(
                interval = task.followUpInterval,
                baseTimeMillis = now,
                settings = settings
            )
        }

        val values = ContentValues().apply {
            put(COL_TITLE, task.title.trim())
            put(COL_DESC, task.description.trim())
            put(COL_CATEGORY, task.category.key)
            put(COL_REPEAT_RULE, task.repeatRule.key)
            put(COL_PRIORITY, task.priority.value)
            put(COL_DEADLINE, task.deadlineMillis)
            put(COL_REMINDER_ENABLED, if (task.reminderEnabled) 1 else 0)
            put(COL_REMINDER_LEAD, task.reminderLeadMinutes)
            put(COL_FOLLOW_UP_MIN, task.followUpInterval.minutes)
            put(COL_PROGRESS, task.progressPercent.coerceIn(0, 100))
            put(COL_FOCUS_MINUTES, task.focusMinutes.coerceAtLeast(0))
            put(COL_COMPLETED, if (task.isCompleted) 1 else 0)
            put(COL_UPDATED_AT, now)
            if (task.completedAtMillis != null) put(COL_COMPLETED_AT, task.completedAtMillis) else putNull(COL_COMPLETED_AT)
            if (task.lastFollowUpAtMillis != null) put(COL_LAST_FOLLOW_UP, task.lastFollowUpAtMillis) else putNull(COL_LAST_FOLLOW_UP)
            if (nextFollowUp != null) put(COL_NEXT_FOLLOW_UP, nextFollowUp) else putNull(COL_NEXT_FOLLOW_UP)
        }

        var id = task.id
        db.beginTransaction()
        try {
            if (id <= 0L) {
                values.put(COL_CREATED_AT, now)
                id = db.insert(TABLE_TASKS, null, values)
            } else {
                db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(id.toString()))
            }

            if (subtaskTitles != null && id > 0L) {
                db.delete(TABLE_SUBTASKS, "$COL_SUB_TASK_ID = ?", arrayOf(id.toString()))
                subtaskTitles.forEach { st ->
                    if (st.title.isNotBlank()) {
                        insertSubtaskRow(db, id, st.title.trim(), st.isDone)
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return id
    }

    /**
     * Records follow-up progress. If a repeating task is completed for the first time,
     * returns the pair (completedTask, newlyCreatedNextOccurrence).
     */
    fun recordFollowUpSync(
        taskId: Long,
        newProgress: Int,
        note: String,
        markComplete: Boolean = false,
        settings: AppSettings? = null
    ): Pair<TaskItem?, TaskItem?> {
        val existing = readTaskByIdSync(taskId) ?: return Pair(null, null)
        val wasCompleted = existing.isCompleted
        val now = System.currentTimeMillis()
        val finalProgress = if (markComplete) 100 else newProgress.coerceIn(0, 100)
        val completed = markComplete || finalProgress >= 100
        val nextFollowUp = if (completed) null else TaskDateHelper.calculateNextFollowUpMillis(
            interval = existing.followUpInterval,
            baseTimeMillis = now,
            settings = settings
        )

        var nextOccurrenceId: Long? = null
        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COL_PROGRESS, finalProgress)
                put(COL_COMPLETED, if (completed) 1 else 0)
                put(COL_UPDATED_AT, now)
                put(COL_LAST_FOLLOW_UP, now)
                if (completed) {
                    put(COL_COMPLETED_AT, now)
                    putNull(COL_NEXT_FOLLOW_UP)
                } else {
                    putNull(COL_COMPLETED_AT)
                    if (nextFollowUp != null) put(COL_NEXT_FOLLOW_UP, nextFollowUp) else putNull(COL_NEXT_FOLLOW_UP)
                }
            }
            db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId.toString()))

            val cleanNote = note.trim().ifEmpty {
                if (completed) "Task poora ho gaya!" else "$finalProgress% kaam ho gaya"
            }
            insertLogRow(db, taskId, finalProgress, cleanNote, now)

            // Spawn next cycle automatically for repeating tasks!
            if (completed && !wasCompleted && existing.repeatRule != RepeatRule.NONE) {
                val nextDeadline = TaskDateHelper.nextRecurrenceDeadlineMillis(
                    deadlineMillis = existing.deadlineMillis,
                    repeatRule = existing.repeatRule,
                    nowMillis = now
                )
                if (nextDeadline != null) {
                    nextOccurrenceId = insertTaskRow(
                        db = db,
                        title = existing.title,
                        description = existing.description,
                        category = existing.category,
                        repeatRule = existing.repeatRule,
                        priority = existing.priority,
                        deadlineMillis = nextDeadline,
                        reminderEnabled = existing.reminderEnabled,
                        reminderLeadMinutes = existing.reminderLeadMinutes,
                        followUpInterval = existing.followUpInterval,
                        progressPercent = 0,
                        focusMinutes = 0,
                        isCompleted = false,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                        completedAtMillis = null,
                        lastFollowUpAtMillis = null,
                        nextFollowUpAtMillis = TaskDateHelper.calculateNextFollowUpMillis(
                            interval = existing.followUpInterval,
                            baseTimeMillis = now,
                            settings = settings
                        )
                    )
                    existing.subtasks.forEach { st ->
                        insertSubtaskRow(db, nextOccurrenceId!!, st.title, false)
                    }
                    insertLogRow(db, nextOccurrenceId!!, 0, "Repeat (${existing.repeatRule.labelHinglish}) se naya cycle bana", now)
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return Pair(
            readTaskByIdSync(taskId),
            nextOccurrenceId?.let { readTaskByIdSync(it) }
        )
    }

    fun addFocusMinutesSync(taskId: Long, minutes: Int): TaskItem? {
        val existing = readTaskByIdSync(taskId) ?: return null
        val now = System.currentTimeMillis()
        val updatedFocus = (existing.focusMinutes + minutes.coerceAtLeast(1))
        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                put(COL_FOCUS_MINUTES, updatedFocus)
                put(COL_UPDATED_AT, now)
            }
            db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId.toString()))
            insertLogRow(
                db = db,
                taskId = taskId,
                progress = existing.progressPercent,
                note = "Focus session: $minutes min kaam kiya (Total ${updatedFocus}m)",
                createdAt = now
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return readTaskByIdSync(taskId)
    }

    fun toggleSubtaskSync(taskId: Long, subtaskId: Long, isDone: Boolean): TaskItem? {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val subValues = ContentValues().apply { put(COL_SUB_DONE, if (isDone) 1 else 0) }
            db.update(TABLE_SUBTASKS, subValues, "$COL_SUB_ID = ?", arrayOf(subtaskId.toString()))

            val updatedSubs = mutableListOf<Subtask>()
            db.rawQuery(
                "SELECT $COL_SUB_ID, $COL_SUB_TASK_ID, $COL_SUB_TITLE, $COL_SUB_DONE FROM $TABLE_SUBTASKS WHERE $COL_SUB_TASK_ID = ?",
                arrayOf(taskId.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    updatedSubs.add(
                        Subtask(
                            id = cursor.getLong(0),
                            taskId = cursor.getLong(1),
                            title = cursor.getString(2),
                            isDone = cursor.getInt(3) == 1
                        )
                    )
                }
            }

            val autoProgress = TaskDateHelper.calculateProgressFromSubtasks(updatedSubs)
            if (autoProgress != null) {
                val values = ContentValues().apply {
                    put(COL_PROGRESS, autoProgress)
                    put(COL_UPDATED_AT, now)
                }
                db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return readTaskByIdSync(taskId)
    }

    fun reopenTaskSync(taskId: Long, settings: AppSettings? = null): TaskItem? {
        val existing = readTaskByIdSync(taskId) ?: return null
        val now = System.currentTimeMillis()
        val nextFollowUp = TaskDateHelper.calculateNextFollowUpMillis(
            interval = existing.followUpInterval,
            baseTimeMillis = now,
            settings = settings
        )
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_COMPLETED, 0)
            put(COL_PROGRESS, existing.progressPercent.coerceAtMost(90))
            putNull(COL_COMPLETED_AT)
            put(COL_UPDATED_AT, now)
            if (nextFollowUp != null) put(COL_NEXT_FOLLOW_UP, nextFollowUp) else putNull(COL_NEXT_FOLLOW_UP)
        }
        db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId.toString()))
        insertLogRow(db, taskId, existing.progressPercent.coerceAtMost(90), "Task wapas open kiya", now)
        return readTaskByIdSync(taskId)
    }

    fun snoozeFollowUpSync(taskId: Long, snoozeMinutes: Long, settings: AppSettings? = null): TaskItem? {
        val now = System.currentTimeMillis()
        val raw = now + snoozeMinutes * 60_000L
        val next = if (settings != null) TaskDateHelper.adjustForQuietHours(raw, settings) else raw
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NEXT_FOLLOW_UP, next)
            put(COL_UPDATED_AT, now)
        }
        db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId.toString()))
        return readTaskByIdSync(taskId)
    }

    fun deleteTaskSync(taskId: Long) {
        writableDatabase.delete(TABLE_TASKS, "$COL_ID = ?", arrayOf(taskId.toString()))
    }

    fun exportToJsonSync(): String {
        val root = JSONObject()
        root.put("app", "KaamTrack")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        val tasksArr = JSONArray()
        readAllTasksSync().forEach { t ->
            val obj = JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("category", t.category.key)
                put("repeatRule", t.repeatRule.key)
                put("priority", t.priority.value)
                put("deadlineMillis", t.deadlineMillis)
                put("reminderEnabled", t.reminderEnabled)
                put("reminderLeadMinutes", t.reminderLeadMinutes)
                put("followUpIntervalMinutes", t.followUpInterval.minutes)
                put("progressPercent", t.progressPercent)
                put("focusMinutes", t.focusMinutes)
                put("isCompleted", t.isCompleted)
                put("createdAtMillis", t.createdAtMillis)
                put("updatedAtMillis", t.updatedAtMillis)
                if (t.completedAtMillis != null) put("completedAtMillis", t.completedAtMillis)
            }
            val subArr = JSONArray()
            t.subtasks.forEach { st ->
                subArr.put(JSONObject().apply {
                    put("title", st.title)
                    put("isDone", st.isDone)
                })
            }
            obj.put("subtasks", subArr)

            val logArr = JSONArray()
            t.logs.forEach { lg ->
                logArr.put(JSONObject().apply {
                    put("progressPercent", lg.progressPercent)
                    put("note", lg.note)
                    put("createdAtMillis", lg.createdAtMillis)
                })
            }
            obj.put("logs", logArr)
            tasksArr.put(obj)
        }
        root.put("tasks", tasksArr)
        return root.toString(2)
    }

    fun importFromJsonSync(jsonText: String): Int {
        val root = JSONObject(jsonText)
        val tasksArr = root.getJSONArray("tasks")
        val db = writableDatabase
        var imported = 0
        db.beginTransaction()
        try {
            for (i in 0 until tasksArr.length()) {
                val obj = tasksArr.getJSONObject(i)
                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue
                val taskId = insertTaskRow(
                    db = db,
                    title = title,
                    description = obj.optString("description"),
                    category = TaskCategory.fromKey(obj.optString("category")),
                    repeatRule = RepeatRule.fromKey(obj.optString("repeatRule")),
                    priority = TaskPriority.fromValue(obj.optInt("priority", 2)),
                    deadlineMillis = obj.optLong("deadlineMillis", System.currentTimeMillis() + 3_600_000L),
                    reminderEnabled = obj.optBoolean("reminderEnabled", true),
                    reminderLeadMinutes = obj.optLong("reminderLeadMinutes", 30L),
                    followUpInterval = FollowUpInterval.fromMinutes(obj.optLong("followUpIntervalMinutes", 120L)),
                    progressPercent = obj.optInt("progressPercent", 0),
                    focusMinutes = obj.optInt("focusMinutes", 0),
                    isCompleted = obj.optBoolean("isCompleted", false),
                    createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                    completedAtMillis = if (obj.has("completedAtMillis")) obj.getLong("completedAtMillis") else null,
                    lastFollowUpAtMillis = null,
                    nextFollowUpAtMillis = null
                )
                val subArr = obj.optJSONArray("subtasks")
                if (subArr != null) {
                    for (j in 0 until subArr.length()) {
                        val sObj = subArr.getJSONObject(j)
                        val stTitle = sObj.optString("title").trim()
                        if (stTitle.isNotEmpty()) {
                            insertSubtaskRow(db, taskId, stTitle, sObj.optBoolean("isDone", false))
                        }
                    }
                }
                val logArr = obj.optJSONArray("logs")
                if (logArr != null) {
                    for (j in 0 until logArr.length()) {
                        val lObj = logArr.getJSONObject(j)
                        insertLogRow(
                            db,
                            taskId,
                            lObj.optInt("progressPercent", 0),
                            lObj.optString("note"),
                            lObj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    }
                }
                imported++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return imported
    }

    companion object {
        const val DB_NAME = "kaamtrack_todo.db"
        const val DB_VERSION = 2

        private const val TABLE_TASKS = "tasks"
        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_DESC = "description"
        private const val COL_CATEGORY = "category"
        private const val COL_REPEAT_RULE = "repeat_rule"
        private const val COL_PRIORITY = "priority"
        private const val COL_DEADLINE = "deadline_millis"
        private const val COL_REMINDER_ENABLED = "reminder_enabled"
        private const val COL_REMINDER_LEAD = "reminder_lead_minutes"
        private const val COL_FOLLOW_UP_MIN = "follow_up_interval_minutes"
        private const val COL_PROGRESS = "progress_percent"
        private const val COL_FOCUS_MINUTES = "focus_minutes"
        private const val COL_COMPLETED = "is_completed"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_UPDATED_AT = "updated_at"
        private const val COL_COMPLETED_AT = "completed_at"
        private const val COL_LAST_FOLLOW_UP = "last_follow_up_at"
        private const val COL_NEXT_FOLLOW_UP = "next_follow_up_at"

        private const val TABLE_SUBTASKS = "subtasks"
        private const val COL_SUB_ID = "sub_id"
        private const val COL_SUB_TASK_ID = "task_id"
        private const val COL_SUB_TITLE = "title"
        private const val COL_SUB_DONE = "is_done"

        private const val TABLE_LOGS = "follow_up_logs"
        private const val COL_LOG_ID = "log_id"
        private const val COL_LOG_TASK_ID = "task_id"
        private const val COL_LOG_PROGRESS = "progress_percent"
        private const val COL_LOG_NOTE = "note"
        private const val COL_LOG_CREATED_AT = "created_at"
    }
}
