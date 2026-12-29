package com.kaamtrack.todo.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaamtrack.todo.data.TaskBucket
import com.kaamtrack.todo.data.TaskCategory
import com.kaamtrack.todo.reminder.NotificationHelper
import com.kaamtrack.todo.ui.MainViewModel
import com.kaamtrack.todo.ui.components.AddEditTaskSheet
import com.kaamtrack.todo.ui.components.FollowUpSheet
import com.kaamtrack.todo.ui.components.InsightsSettingsSheet
import com.kaamtrack.todo.ui.components.TaskCard
import com.kaamtrack.todo.ui.components.WidgetPreviewSheet
import com.kaamtrack.todo.ui.theme.AmberAlert
import com.kaamtrack.todo.ui.theme.DangerRed

@Composable
fun HomeScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.openAddTask() },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Naya Kaam", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KaamTrack",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (state.settings.morningSummaryEnabled) {
                            "Subah summary: ${state.settings.formatMorningTime()} • ${state.insights.currentStreakDays}d streak"
                        } else {
                            "Purane kaam tab tak save, jab tak Done na ho"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { viewModel.openInsightsSheet() },
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = "Insights & Settings",
                            modifier = Modifier
                                .padding(9.dp)
                                .size(19.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = { viewModel.openWidgetSheet() },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = "Widget",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Widget",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Notification permission banner (Android 13+)
            AnimatedVisibility(visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.NotificationsOff, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Reminder, summary & follow-up ke liye notifications on karo",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        TextButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        ) {
                            Text("On Karo", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Compact Summary Metrics Row + Top 3 Focus Mode toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatCard(
                    title = "Purane",
                    value = state.overdueTotal.toString(),
                    accent = if (state.overdueTotal > 0) DangerRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectBucket(TaskBucket.OVERDUE) }
                )
                SummaryStatCard(
                    title = "Pending",
                    value = state.pendingTotal.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectBucket(TaskBucket.TODAY) }
                )
                SummaryStatCard(
                    title = "Top 3 Focus",
                    value = if (state.focusModeEnabled) "ON" else "⚡",
                    accent = if (state.focusModeEnabled) AmberAlert else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.toggleFocusMode() }
                )
            }

            // Search bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearch(it) },
                placeholder = { Text("Task ya category dhundho...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (state.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.updateSearch("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Bucket Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.focusModeEnabled,
                    onClick = { viewModel.toggleFocusMode() },
                    leadingIcon = { Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Focus Top 3", fontWeight = FontWeight.Bold) }
                )
                val orderedBuckets = listOf(
                    TaskBucket.OVERDUE,
                    TaskBucket.TODAY,
                    TaskBucket.UPCOMING,
                    TaskBucket.COMPLETED
                )
                orderedBuckets.forEach { bucket ->
                    val count = state.bucketCounts[bucket] ?: 0
                    val isSelected = !state.focusModeEnabled && state.selectedBucket == bucket
                    val isOverdueAlert = bucket == TaskBucket.OVERDUE && count > 0
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectBucket(bucket) },
                        label = {
                            Text(
                                text = "${bucket.labelHinglish} ($count)",
                                fontWeight = if (isSelected || isOverdueAlert) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = if (isOverdueAlert && !isSelected) {
                            FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                labelColor = MaterialTheme.colorScheme.error
                            )
                        } else {
                            FilterChipDefaults.filterChipColors()
                        }
                    )
                }
            }

            // Category Filter Strip
            if (!state.focusModeEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text("Sab", style = MaterialTheme.typography.labelSmall) }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { viewModel.selectCategory(cat) },
                            label = {
                                Text(
                                    text = "${cat.emoji} ${cat.labelHinglish}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }

            // Task List or Empty State
            if (state.filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = when {
                                state.focusModeEnabled -> "Sab pending kaam complete hai! 🎉"
                                state.selectedBucket == TaskBucket.OVERDUE -> "Koi purana task pending nahi hai! Zabardast 🎉"
                                state.selectedBucket == TaskBucket.TODAY -> "Aaj ke liye sab clear hai!"
                                state.selectedBucket == TaskBucket.UPCOMING -> "Abhi koi aane wala task set nahi hai"
                                else -> "Is filter me koi task nahi mila"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.openAddTask() },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Naya Kaam Jodo")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.focusModeEnabled) {
                        item(key = "focus_hint") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "⚡ Focus Mode: Overdue + Priority ke hisaab se sabse zaroori Top 3 kaam!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else if (state.selectedBucket == TaskBucket.OVERDUE) {
                        item(key = "overdue_hint") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "Ye tasks pichli deadlines ke hain aur yahan save rehte hain jab tak aap Done na karo.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    items(state.filteredTasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onOpenFollowUp = { viewModel.openFollowUp(task.id) },
                            onQuickComplete = { viewModel.quickComplete(task) },
                            onQuickPlus25 = { viewModel.quickPlus25(task) },
                            onEdit = { viewModel.openEditTask(task) },
                            onReopen = { viewModel.reopenTask(task) },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }
            }
        }
    }

    if (state.isAddSheetOpen) {
        AddEditTaskSheet(
            existingTask = state.editingTask,
            onDismiss = { viewModel.closeAddEditSheet() },
            onSave = { task, subtasks -> viewModel.saveTask(task, subtasks) }
        )
    }

    val activeFollowUp = state.activeFollowUpTask
    if (activeFollowUp != null) {
        FollowUpSheet(
            task = activeFollowUp,
            onDismiss = { viewModel.closeFollowUp() },
            onSaveProgress = { progress, note, markComplete ->
                viewModel.recordFollowUp(activeFollowUp.id, progress, note, markComplete)
            },
            onToggleSubtask = { subId, isDone ->
                viewModel.toggleSubtask(activeFollowUp.id, subId, isDone)
            },
            onLogFocusMinutes = { mins ->
                viewModel.addFocusMinutes(activeFollowUp.id, mins)
            },
            onSnooze = { viewModel.snoozeFollowUp(activeFollowUp.id, 60) }
        )
    }

    if (state.isWidgetSheetOpen) {
        WidgetPreviewSheet(
            pendingTasks = state.allTasks.filter { !it.isCompleted },
            onDismiss = { viewModel.closeWidgetSheet() },
            onTestNotification = { viewModel.sendTestNotification() }
        )
    }

    if (state.isInsightsSheetOpen) {
        InsightsSettingsSheet(
            insights = state.insights,
            settings = state.settings,
            onDismiss = { viewModel.closeInsightsSheet() },
            onSaveSettings = { viewModel.saveSettings(it) },
            onTestMorningSummary = { viewModel.sendTestMorningSummary() },
            onExportJson = { viewModel.exportBackupJson() },
            onImportJson = { viewModel.importBackupJson(it) }
        )
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
