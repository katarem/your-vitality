package com.katarem.yourvitality.ui.reminder

import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettings
import kotlinx.datetime.LocalTime

/**
 * The reminders card. [showNotificationsBlocked] is set when the user wants reminders but the app may not post
 * notifications; [requestPermission] asks the screen to show the system permission prompt once.
 */
data class WorkoutRemindersUiState(
    val isLoading: Boolean = true,
    val enabled: Boolean = WorkoutReminderSettings.DEFAULT.enabled,
    val time: LocalTime = WorkoutReminderSettings.DEFAULT.time,
    val showNotificationsBlocked: Boolean = false,
    val requestPermission: Boolean = false,
    val isTimePickerOpen: Boolean = false,
    val showStorageError: Boolean = false,
)

sealed interface WorkoutRemindersEvent {
    data class EnabledChanged(
        val enabled: Boolean,
    ) : WorkoutRemindersEvent

    /** The screen showed the system permission prompt asked for by [WorkoutRemindersUiState.requestPermission]. */
    data object PermissionRequestLaunched : WorkoutRemindersEvent

    /** The user answered the permission prompt; the answer is read back from the permission itself. */
    data object PermissionRequestFinished : WorkoutRemindersEvent

    data object TimeClicked : WorkoutRemindersEvent

    data object TimePickerDismissed : WorkoutRemindersEvent

    data class TimePicked(
        val time: LocalTime,
    ) : WorkoutRemindersEvent

    data object OpenNotificationSettings : WorkoutRemindersEvent

    /** The user may be back from the system settings, where notifications can be allowed or blocked. */
    data object ScreenResumed : WorkoutRemindersEvent
}
