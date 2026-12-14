package com.katarem.yourvitality.data.reminder

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettings
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Stores the reminder settings in their own Preferences DataStore; the time is kept as minutes since midnight. */
class DataStoreWorkoutReminderSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : WorkoutReminderSettingsRepository {
    override val settings: Flow<WorkoutReminderSettings> = dataStore.data.map { it.toSettings() }

    override suspend fun save(settings: WorkoutReminderSettings) {
        dataStore.edit { preferences ->
            preferences[Keys.enabled] = settings.enabled
            preferences[Keys.minuteOfDay] = settings.time.hour * MINUTES_PER_HOUR + settings.time.minute
        }
    }

    override suspend fun lastHandledDay(): LocalDate? =
        dataStore.data.first()[Keys.lastHandledEpochDay]?.let { LocalDate.fromEpochDays(it) }

    override suspend fun saveLastHandledDay(day: LocalDate) {
        dataStore.edit { preferences -> preferences[Keys.lastHandledEpochDay] = day.toEpochDays() }
    }

    /** Missing or out-of-range values fall back to the defaults instead of failing. */
    private fun Preferences.toSettings(): WorkoutReminderSettings {
        val default = WorkoutReminderSettings.DEFAULT
        val time =
            this[Keys.minuteOfDay]
                ?.takeIf { it in 0 until MINUTES_PER_DAY }
                ?.let { LocalTime(hour = it / MINUTES_PER_HOUR, minute = it % MINUTES_PER_HOUR) }
                ?: default.time
        return WorkoutReminderSettings(enabled = this[Keys.enabled] ?: default.enabled, time = time)
    }

    private object Keys {
        val enabled = booleanPreferencesKey("reminders_enabled")
        val minuteOfDay = intPreferencesKey("reminder_minute_of_day")
        val lastHandledEpochDay = longPreferencesKey("last_reminder_epoch_day")
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
        const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
    }
}
