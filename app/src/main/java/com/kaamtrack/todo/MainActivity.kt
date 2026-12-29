package com.kaamtrack.todo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kaamtrack.todo.reminder.NotificationHelper
import com.kaamtrack.todo.ui.MainViewModel
import com.kaamtrack.todo.ui.screens.HomeScreen
import com.kaamtrack.todo.ui.theme.KaamTrackTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)

        setContent {
            KaamTrackTheme {
                HomeScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTasks()
    }

    private fun handleDeepLink(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_ADD_TASK, false)) {
            viewModel.openAddTask()
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_ADD_TASK)
        }
        val followUpTaskId = intent.getLongExtra(NotificationHelper.EXTRA_OPEN_FOLLOW_UP_TASK_ID, -1L)
        if (followUpTaskId > 0L) {
            viewModel.openFollowUp(followUpTaskId)
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_FOLLOW_UP_TASK_ID)
        }
    }
}
