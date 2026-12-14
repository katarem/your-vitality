package com.katarem.yourvitality.domain.reminder

import kotlinx.datetime.LocalTime

/** Whether the user wants a reminder on training days, and at what local time. */
data class WorkoutReminderSettings(
    val enabled: Boolean,
    val time: LocalTime,
) {
    companion object {
        /** Off until the user turns reminders on; 18:00 is a common after-work training time. */
        val DEFAULT = WorkoutReminderSettings(enabled = false, time = LocalTime(hour = 18, minute = 0))
    }
}
