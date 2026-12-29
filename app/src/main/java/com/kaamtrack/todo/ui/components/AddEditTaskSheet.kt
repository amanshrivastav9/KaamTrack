package com.kaamtrack.todo.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaamtrack.todo.data.FollowUpInterval
import com.kaamtrack.todo.data.RepeatRule
import com.kaamtrack.todo.data.Subtask
import com.kaamtrack.todo.data.TaskCategory
import com.kaamtrack.todo.data.TaskDateHelper
import com.kaamtrack.todo.data.TaskItem
import com.kaamtrack.todo.data.TaskPriority
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskSheet(
    existingTask: TaskItem?,
    onDismiss: () -> Unit,
    onSave: (TaskItem, List<Subtask>) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val zoneId = ZoneId.systemDefault()

    var title by remember(existingTask) { mutableStateOf(existingTask?.title ?: "") }
    var description by remember(existingTask) { mutableStateOf(existingTask?.description ?: "") }
    var category by remember(existingTask) { mutableStateOf(existingTask?.category ?: TaskCategory.WORK) }
    var repeatRule by remember(existingTask) { mutableStateOf(existingTask?.repeatRule ?: RepeatRule.NONE) }
    var priority by remember(existingTask) { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var deadlineMillis by remember(existingTask) {
        mutableLongStateOf(existingTask?.deadlineMillis ?: TaskDateHelper.todayEveningMillis(zoneId))
    }
    var reminderEnabled by remember(existingTask) { mutableStateOf(existingTask?.reminderEnabled ?: true) }
    var reminderLeadMinutes by remember(existingTask) {
        mutableLongStateOf(existingTask?.reminderLeadMinutes ?: 30L)
    }
    var followUpInterval by remember(existingTask) {
        mutableStateOf(existingTask?.followUpInterval ?: FollowUpInterval.HOURLY_2)
    }
    var newSubtaskText by remember { mutableStateOf("") }
    val subtasks = remember(existingTask) {
        mutableStateListOf<Subtask>().apply {
            addAll(existingTask?.subtasks.orEmpty())
        }
    }
    var titleError by remember { mutableStateOf(false) }

    fun pickDate() {
        val current = Instant.ofEpochMilli(deadlineMillis).atZone(zoneId)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val updated = LocalDateTime.of(
                    LocalDate.of(year, month + 1, dayOfMonth),
                    current.toLocalTime()
                )
                deadlineMillis = updated.atZone(zoneId).toInstant().toEpochMilli()
            },
            current.year,
            current.monthValue - 1,
            current.dayOfMonth
        ).show()
    }

    fun pickTime() {
        val current = Instant.ofEpochMilli(deadlineMillis).atZone(zoneId)
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val updated = LocalDateTime.of(
                    current.toLocalDate(),
                    LocalTime.of(hourOfDay, minute)
                )
                deadlineMillis = updated.atZone(zoneId).toInstant().toEpochMilli()
            },
            current.hour,
            current.minute,
            false
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (existingTask == null) "Naya Kaam Jodo" else "Task Edit Karo",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Category, deadline aur follow-up set karo — complete hone tak saved rahega.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError && it.isNotBlank()) titleError = false
                },
                label = { Text("Kya kaam hai?") },
                placeholder = { Text("Jaise: GST report submit karna") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Please task ka naam likho") }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Note / Detail (optional)") },
                placeholder = { Text("Kuch yaad rakhne ki baat...") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Category selector
            Text(
                text = "Category",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text("${cat.emoji} ${cat.labelHinglish}") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Priority
            Text(
                text = "Kitna zaroori hai?",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.labelHinglish) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Deadline
            Text(
                text = "Deadline (Kab tak poora karna hai?)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = false,
                    onClick = { deadlineMillis = TaskDateHelper.todayEveningMillis(zoneId) },
                    label = { Text("Aaj Shaam") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        deadlineMillis = LocalDate.now(zoneId).plusDays(1)
                            .atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
                    },
                    label = { Text("Kal 6 PM") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        deadlineMillis = LocalDate.now(zoneId).plusDays(3)
                            .atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
                    },
                    label = { Text("3 Din Baad") }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        deadlineMillis = LocalDate.now(zoneId).plusDays(7)
                            .atTime(18, 0).atZone(zoneId).toInstant().toEpochMilli()
                    },
                    label = { Text("1 Hafta") }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickDate() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        TaskDateHelper.formatDateTime(deadlineMillis, zoneId).substringBefore(","),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = { pickTime() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        TaskDateHelper.formatDateTime(deadlineMillis, zoneId).substringAfter(", "),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Repeat Rule
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Repeat, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Repeat Rule (Auto next cycle)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RepeatRule.entries.forEach { rule ->
                    FilterChip(
                        selected = repeatRule == rule,
                        onClick = { repeatRule = rule },
                        label = { Text(rule.labelHinglish) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Reminder switch + offset
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Time pe Reminder bhejo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Deadline se pehle notification milega",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }
            if (reminderEnabled) {
                Spacer(modifier = Modifier.height(4.dp))
                val offsets = listOf(0L to "Usi time", 15L to "15m pehle", 30L to "30m pehle", 60L to "1h pehle")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    offsets.forEach { (mins, label) ->
                        FilterChip(
                            selected = reminderLeadMinutes == mins,
                            onClick = { reminderLeadMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Follow-up interval
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Follow-up: \"Kitna kaam hua?\"",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "Quiet Hours me auto-pause hoga, subah phir yaad dilayega.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FollowUpInterval.entries.forEach { interval ->
                    FilterChip(
                        selected = followUpInterval == interval,
                        onClick = { followUpInterval = interval },
                        label = { Text(interval.labelHinglish) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtasks / Checklist
            Text(
                text = "Chhote Steps / Checklist (optional)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSubtaskText,
                    onValueChange = { newSubtaskText = it },
                    placeholder = { Text("Ek step likho...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        if (newSubtaskText.isNotBlank()) {
                            subtasks.add(Subtask(title = newSubtaskText.trim(), isDone = false))
                            newSubtaskText = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add step")
                }
            }
            if (subtasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                subtasks.forEachIndexed { index, sub ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}. ${sub.title}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        IconButton(
                            onClick = { subtasks.removeAt(index) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, "Remove", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = true
                        return@Button
                    }
                    val autoProgress = TaskDateHelper.calculateProgressFromSubtasks(subtasks)
                    val finalProgress = existingTask?.progressPercent ?: autoProgress ?: 0
                    val updatedTask = (existingTask ?: TaskItem(
                        title = title.trim(),
                        deadlineMillis = deadlineMillis
                    )).copy(
                        title = title.trim(),
                        description = description.trim(),
                        category = category,
                        repeatRule = repeatRule,
                        priority = priority,
                        deadlineMillis = deadlineMillis,
                        reminderEnabled = reminderEnabled,
                        reminderLeadMinutes = reminderLeadMinutes,
                        followUpInterval = followUpInterval,
                        progressPercent = finalProgress,
                        nextFollowUpAtMillis = if (followUpInterval == FollowUpInterval.OFF) {
                            null
                        } else {
                            TaskDateHelper.calculateNextFollowUpMillis(followUpInterval)
                        }
                    )
                    onSave(updatedTask, subtasks.toList())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (existingTask == null) "Task Save Karo" else "Changes Save Karo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
