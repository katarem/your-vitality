package com.katarem.yourvitality.ui.reminder

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.datetime.LocalTime

@Preview
@Composable
private fun WorkoutRemindersOffPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutRemindersContent(state = WorkoutRemindersUiState(isLoading = false), onEvent = {})
    }
}

@Preview
@Composable
private fun WorkoutRemindersOnDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        WorkoutRemindersContent(
            state = WorkoutRemindersUiState(isLoading = false, enabled = true, time = LocalTime(7, 30)),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutRemindersBlockedPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutRemindersContent(
            state = WorkoutRemindersUiState(isLoading = false, enabled = true, showNotificationsBlocked = true),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutRemindersStorageErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutRemindersContent(
            state = WorkoutRemindersUiState(isLoading = false, showStorageError = true),
            onEvent = {},
        )
    }
}
