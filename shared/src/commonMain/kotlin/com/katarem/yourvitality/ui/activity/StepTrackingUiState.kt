package com.katarem.yourvitality.ui.activity

import com.katarem.yourvitality.domain.activity.StepTrackingSettings

/**
 * The activity tracking card. [goalInput] keeps the goal as typed; [savedGoal] is the stored one.
 * [showPermissionDenied] is set when the user wants steps counted but the app may not read them;
 * [requestPermission] asks the screen to show the system permission prompt once.
 */
data class StepTrackingUiState(
    val isLoading: Boolean = true,
    val enabled: Boolean = StepTrackingSettings.DEFAULT.enabled,
    val sensorAvailable: Boolean = true,
    val savedGoal: Int = StepTrackingSettings.DEFAULT.dailyGoal,
    val goalInput: String = StepTrackingSettings.DEFAULT.dailyGoal.toString(),
    val goalError: StepGoalError? = null,
    val goalSaved: Boolean = false,
    val showPermissionDenied: Boolean = false,
    val requestPermission: Boolean = false,
    val showStorageError: Boolean = false,
)

enum class StepGoalError {
    INVALID_WHOLE_NUMBER,
    OUT_OF_RANGE,
}

sealed interface StepTrackingEvent {
    data class EnabledChanged(
        val enabled: Boolean,
    ) : StepTrackingEvent

    /** The screen showed the system permission prompt asked for by [StepTrackingUiState.requestPermission]. */
    data object PermissionRequestLaunched : StepTrackingEvent

    /** The user answered the permission prompt; the answer is read back from the permission itself. */
    data object PermissionRequestFinished : StepTrackingEvent

    data class GoalChanged(
        val text: String,
    ) : StepTrackingEvent

    data object SaveGoal : StepTrackingEvent

    data object OpenPermissionSettings : StepTrackingEvent

    /** The user may be back from the system settings, where the permission can be allowed or revoked. */
    data object ScreenResumed : StepTrackingEvent
}
