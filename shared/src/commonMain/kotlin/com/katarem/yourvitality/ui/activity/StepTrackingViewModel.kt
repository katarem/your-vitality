package com.katarem.yourvitality.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.domain.activity.StepTrackingSettings
import com.katarem.yourvitality.platform.ActivityRecognitionPermission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException

/**
 * Turns step counting on and off and sets the daily step goal. Turning it on first makes sure the app may read the
 * step counter, asking the user when the system allows it; counting stays off while it may not.
 *
 * Storage failures are shown to the user as a message; the app has no logger to report them to.
 */
@Suppress("SwallowedException")
class StepTrackingViewModel(
    private val stepTracking: StepTracking,
    private val permission: ActivityRecognitionPermission,
) : ViewModel() {
    private val mutableState = MutableStateFlow(StepTrackingUiState())
    val state: StateFlow<StepTrackingUiState> = mutableState.asStateFlow()

    init {
        observeStatus()
    }

    fun onEvent(event: StepTrackingEvent) {
        when (event) {
            is StepTrackingEvent.EnabledChanged -> {
                onEnabledChanged(event.enabled)
            }

            StepTrackingEvent.PermissionRequestLaunched -> {
                mutableState.update { it.copy(requestPermission = false) }
            }

            StepTrackingEvent.PermissionRequestFinished -> {
                onPermissionRequestFinished()
            }

            is StepTrackingEvent.GoalChanged -> {
                mutableState.update {
                    it.copy(goalInput = event.text, goalError = null, goalSaved = false)
                }
            }

            StepTrackingEvent.SaveGoal -> {
                onSaveGoal()
            }

            StepTrackingEvent.OpenPermissionSettings -> {
                permission.openSettings()
            }

            StepTrackingEvent.ScreenResumed -> {
                onScreenResumed()
            }
        }
    }

    private fun observeStatus() {
        viewModelScope.launch {
            stepTracking.status
                .catch { mutableState.update { it.copy(isLoading = false, showStorageError = true) } }
                .collect { status ->
                    mutableState.update { current ->
                        val goal = status.settings.dailyGoal
                        current.copy(
                            isLoading = false,
                            enabled = status.settings.enabled,
                            sensorAvailable = status.sensorAvailable,
                            savedGoal = goal,
                            // The typed goal is kept while the user is editing it.
                            goalInput =
                                if (current.goalInput ==
                                    current.savedGoal.toString()
                                ) {
                                    goal.toString()
                                } else {
                                    current.goalInput
                                },
                            showPermissionDenied =
                                !status.permissionGranted && (status.settings.enabled || current.showPermissionDenied),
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
        stepTracking.refreshPermission()
        if (permission.isGranted()) {
            save(currentSettings().copy(enabled = true))
        } else {
            mutableState.update { it.copy(showPermissionDenied = true) }
        }
    }

    private fun onScreenResumed() {
        stepTracking.refreshPermission()
        val granted = permission.isGranted()
        mutableState.update { it.copy(showPermissionDenied = !granted && (it.enabled || it.showPermissionDenied)) }
    }

    private fun onSaveGoal() {
        val text = state.value.goalInput.trim()
        val goal = text.toIntOrNull()
        val error =
            when {
                goal == null -> {
                    StepGoalError.INVALID_WHOLE_NUMBER
                }

                goal !in StepTrackingSettings.MIN_DAILY_GOAL..StepTrackingSettings.MAX_DAILY_GOAL -> {
                    StepGoalError.OUT_OF_RANGE
                }

                else -> {
                    null
                }
            }
        if (goal == null || error != null) {
            mutableState.update { it.copy(goalError = error, goalSaved = false) }
            return
        }
        mutableState.update { it.copy(goalInput = goal.toString()) }
        save(currentSettings().copy(dailyGoal = goal), onSaved = { mutableState.update { it.copy(goalSaved = true) } })
    }

    /**
     * Shows [settings] at once, so a second change made before storage answers builds on this one, and goes back to
     * the previous settings if they cannot be saved.
     */
    private fun save(
        settings: StepTrackingSettings,
        onSaved: () -> Unit = {},
    ) {
        val previous = currentSettings()
        val granted = permission.isGranted()
        mutableState.update {
            val turnedOff = it.enabled && !settings.enabled
            it.copy(
                enabled = settings.enabled,
                savedGoal = settings.dailyGoal,
                showStorageError = false,
                showPermissionDenied = !granted && !turnedOff && (settings.enabled || it.showPermissionDenied),
            )
        }
        viewModelScope.launch {
            try {
                stepTracking.update(settings)
                onSaved()
            } catch (error: IOException) {
                mutableState.update {
                    it.copy(enabled = previous.enabled, savedGoal = previous.dailyGoal, showStorageError = true)
                }
            }
        }
    }

    private fun currentSettings(): StepTrackingSettings =
        state.value.let { StepTrackingSettings(enabled = it.enabled, dailyGoal = it.savedGoal) }
}
