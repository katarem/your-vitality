package com.katarem.yourvitality.domain.reminder

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Stores the reminder settings and which day's reminder was last handled. Failures are `okio.IOException`. */
interface WorkoutReminderSettingsRepository {
    /** The saved settings, or [WorkoutReminderSettings.DEFAULT] until the user changes them. */
    val settings: Flow<WorkoutReminderSettings>

    suspend fun save(settings: WorkoutReminderSettings)

    /** The local day whose reminder was last handled (posted or skipped), or `null` if none was. */
    suspend fun lastHandledDay(): LocalDate?

    suspend fun saveLastHandledDay(day: LocalDate)
}
