package com.katarem.yourvitality.domain.reminder

/** Shows the reminder to the user; does nothing when the app is not allowed to post notifications. */
interface ReminderNotifier {
    suspend fun show(reminder: WorkoutReminder)
}
