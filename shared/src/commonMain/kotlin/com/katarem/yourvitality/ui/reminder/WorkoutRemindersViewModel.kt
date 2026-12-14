package com.katarem.yourvitality.ui.reminder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettings
import com.katarem.yourvitality.domain.reminder.WorkoutReminders
import com.katarem.yourvitality.platform.NotificationPermission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException

/**
 * Turns reminders on and off and sets their time. Turning them on first makes sure the app may post notifications,
 * asking the user when the system allows it; reminders stay off while notifications are not allowed.
 *
 * Storage failures are shown to the user as a message; the app has no logger to report them to.
 */
@Suppress("SwallowedException")
class WorkoutRemindersViewModel(
    private val reminders: WorkoutReminders,
    private val permission: NotificationPermission,
) : ViewModel() {
    private val mutableState = MutableStateFlow(WorkoutRemindersUiState())
    val state: StateFlow<WorkoutRemindersUiState> = mutableState.asStateFlow()

    init {
        observeSettings()
    }

    fun onEvent(event: WorkoutRemindersEvent) {
        when (event) {
            is WorkoutRemindersEvent.EnabledChanged -> {
                onEnabledChanged(event.enabled)
            }

            WorkoutRemindersEvent.PermissionRequestLaunched -> {
                mutableState.update {
                    it.copy(
                        requestPermission = false,
                    )
                }
            }

            WorkoutRemindersEvent.PermissionRequestFinished -> {
                onPermissionRequestFinished()
            }

            WorkoutRemindersEvent.TimeClicked -> {
                mutableState.update { it.copy(isTimePickerOpen = true) }
            }

            WorkoutRemindersEvent.TimePickerDismissed -> {
                mutableState.update { it.copy(isTimePickerOpen = false) }
            }

            is WorkoutRemindersEvent.TimePicked -> {
                onTimePicked(event)
            }

            WorkoutRemindersEvent.OpenNotificationSettings -> {
                permission.openSettings()
            }

            WorkoutRemindersEvent.ScreenResumed -> {
                refreshNotificationsBlocked()
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            reminders.settings
                .catch { mutableState.update { it.copy(isLoading = false, showStorageError = true) } }
                .collect { settings ->
                    mutableState.update { current ->
                        current.copy(
                            isLoading = false,
                            enabled = settings.enabled,
                            time = settings.time,
                            showNotificationsBlocked =
                                !permission.isGranted() && (settings.enabled || current.showNotificationsBlocked),
                        )
                    }
                }
        }
    }

    private fun onEnabledChanged(enabled: Boolean) {
        when {
            !enabled -> save(currentSettings().copy(enabled = false))
            permission.isGranted() -> save(currentSettings().copy(enabled = true))
            else -> mutableState.update { it.copy(requestPermission = true) }
        }
    }

    private fun onPermissionRequestFinished() {
        if (permission.isGranted()) {
            save(currentSettings().copy(enabled = true))
        } else {
            mutableState.update { it.copy(showNotificationsBlocked = true) }
        }
    }

    private fun onTimePicked(event: WorkoutRemindersEvent.TimePicked) {
        mutableState.update { it.copy(isTimePickerOpen = false) }
        save(currentSettings().copy(time = event.time))
    }

    /**
     * After a denial the hint stays until notifications are allowed; while reminders are on it follows the
     * permission.
     */
    private fun refreshNotificationsBlocked() {
        val granted = permission.isGranted()
        mutableState.update {
            it.copy(
                showNotificationsBlocked = !granted && (it.enabled || it.showNotificationsBlocked),
            )
        }
    }

    /**
     * Shows [settings] at once, so a second change made before storage answers builds on this one, and goes back to
     * the previous settings if they cannot be saved.
     */
    private fun save(settings: WorkoutReminderSettings) {
        val previous = currentSettings()
        val granted = permission.isGranted()
        mutableState.update {
            val turnedOff = it.enabled && !settings.enabled
            it.copy(
                enabled = settings.enabled,
                time = settings.time,
                showStorageError = false,
                showNotificationsBlocked = !granted && !turnedOff && (settings.enabled || it.showNotificationsBlocked),
            )
        }
        viewModelScope.launch {
            try {
                reminders.update(settings)
            } catch (error: IOException) {
                mutableState.update {
                    it.copy(enabled = previous.enabled, time = previous.time, showStorageError = true)
                }
            }
        }
    }

    private fun currentSettings(): WorkoutReminderSettings =
        state.value.let { WorkoutReminderSettings(enabled = it.enabled, time = it.time) }
}
