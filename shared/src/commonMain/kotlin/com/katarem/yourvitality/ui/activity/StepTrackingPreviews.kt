package com.katarem.yourvitality.ui.activity

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.ui.theme.YourVitalityTheme

@Preview
@Composable
private fun StepTrackingOffPreview() {
    YourVitalityTheme(darkTheme = false) {
        StepTrackingContent(state = StepTrackingUiState(isLoading = false), onEvent = {})
    }
}

@Preview
@Composable
private fun StepTrackingOnDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        StepTrackingContent(
            state = StepTrackingUiState(isLoading = false, enabled = true, savedGoal = 10_000, goalInput = "10000"),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun StepTrackingPermissionDeniedPreview() {
    YourVitalityTheme(darkTheme = false) {
        StepTrackingContent(
            state = StepTrackingUiState(isLoading = false, showPermissionDenied = true),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun StepTrackingNoSensorPreview() {
    YourVitalityTheme(darkTheme = false) {
        StepTrackingContent(state = StepTrackingUiState(isLoading = false, sensorAvailable = false), onEvent = {})
    }
}

@Preview
@Composable
private fun StepTrackingGoalErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        StepTrackingContent(
            state =
                StepTrackingUiState(
                    isLoading = false,
                    goalInput = "200",
                    goalError = StepGoalError.OUT_OF_RANGE,
                ),
            onEvent = {},
        )
    }
}
