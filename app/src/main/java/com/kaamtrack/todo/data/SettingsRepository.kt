package com.kaamtrack.todo.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(loadSync())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun loadSync(): AppSettings {
        return AppSettings(
            morningSummaryEnabled = prefs.getBoolean(KEY_MORNING_ENABLED, true),
            morningSummaryHour = prefs.getInt(KEY_MORNING_HOUR, 8),
            morningSummaryMinute = prefs.getInt(KEY_MORNING_MIN, 30),
            quietHoursEnabled = prefs.getBoolean(KEY_QUIET_ENABLED, true),
            quietStartHour = prefs.getInt(KEY_QUIET_START_H, 22),
            quietStartMinute = prefs.getInt(KEY_QUIET_START_M, 30),
            quietEndHour = prefs.getInt(KEY_QUIET_END_H, 7),
            quietEndMinute = prefs.getInt(KEY_QUIET_END_M, 30)
        )
    }

    fun update(newSettings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_MORNING_ENABLED, newSettings.morningSummaryEnabled)
            .putInt(KEY_MORNING_HOUR, newSettings.morningSummaryHour.coerceIn(0, 23))
            .putInt(KEY_MORNING_MIN, newSettings.morningSummaryMinute.coerceIn(0, 59))
            .putBoolean(KEY_QUIET_ENABLED, newSettings.quietHoursEnabled)
            .putInt(KEY_QUIET_START_H, newSettings.quietStartHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_START_M, newSettings.quietStartMinute.coerceIn(0, 59))
            .putInt(KEY_QUIET_END_H, newSettings.quietEndHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_END_M, newSettings.quietEndMinute.coerceIn(0, 59))
            .apply()
        _settings.value = loadSync()
    }

    companion object {
        private const val PREFS_NAME = "kaamtrack_settings"
        private const val KEY_MORNING_ENABLED = "morning_summary_enabled"
        private const val KEY_MORNING_HOUR = "morning_summary_hour"
        private const val KEY_MORNING_MIN = "morning_summary_min"
        private const val KEY_QUIET_ENABLED = "quiet_hours_enabled"
        private const val KEY_QUIET_START_H = "quiet_start_hour"
        private const val KEY_QUIET_START_M = "quiet_start_min"
        private const val KEY_QUIET_END_H = "quiet_end_hour"
        private const val KEY_QUIET_END_M = "quiet_end_min"

        @Volatile
        private var INSTANCE: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(context).also { INSTANCE = it }
            }
        }
    }
}
