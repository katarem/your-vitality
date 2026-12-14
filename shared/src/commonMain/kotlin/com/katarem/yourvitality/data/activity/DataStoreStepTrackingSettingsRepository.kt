package com.katarem.yourvitality.data.activity

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.katarem.yourvitality.domain.activity.StepTrackingSettings
import com.katarem.yourvitality.domain.activity.StepTrackingSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Stores the step tracking settings in their own Preferences DataStore. */
class DataStoreStepTrackingSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : StepTrackingSettingsRepository {
    override val settings: Flow<StepTrackingSettings> = dataStore.data.map { it.toSettings() }

    override suspend fun save(settings: StepTrackingSettings) {
        dataStore.edit { preferences ->
            preferences[Keys.enabled] = settings.enabled
            preferences[Keys.dailyGoal] = settings.dailyGoal
        }
    }

    /** Missing or out-of-range values fall back to the defaults instead of failing. */
    private fun Preferences.toSettings(): StepTrackingSettings {
        val default = StepTrackingSettings.DEFAULT
        val goalRange = StepTrackingSettings.MIN_DAILY_GOAL..StepTrackingSettings.MAX_DAILY_GOAL
        return StepTrackingSettings(
            enabled = this[Keys.enabled] ?: default.enabled,
            dailyGoal = this[Keys.dailyGoal]?.takeIf { it in goalRange } ?: default.dailyGoal,
        )
    }

    private object Keys {
        val enabled = booleanPreferencesKey("step_tracking_enabled")
        val dailyGoal = intPreferencesKey("daily_step_goal")
    }
}
