package com.katarem.yourvitality.domain.activity

import kotlinx.coroutines.flow.Flow

/** Stores the step tracking settings. Failures are `okio.IOException`. */
interface StepTrackingSettingsRepository {
    /** The saved settings, or [StepTrackingSettings.DEFAULT] until the user changes them. */
    val settings: Flow<StepTrackingSettings>

    suspend fun save(settings: StepTrackingSettings)
}
