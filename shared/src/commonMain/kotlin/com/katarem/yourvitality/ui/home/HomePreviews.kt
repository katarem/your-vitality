package com.katarem.yourvitality.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.DayOfWeek

private val previewTraining =
    HomeUiState(
        isLoading = false,
        todaysWorkout =
            TodaysWorkoutUi.Training(
                planName = "Full body",
                exercises =
                    persistentListOf(
                        TodaysExerciseUi(name = "Squat", sets = 4, reps = 8, weightKg = "60"),
                        TodaysExerciseUi(name = "Push-up", sets = 3, reps = 15, weightKg = null),
                    ),
            ),
    )

@Preview
@Composable
private fun HomeContentTrainingPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(state = previewTraining, onCreatePlan = {})
    }
}

@Preview
@Composable
private fun HomeContentTrainingDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        HomeContent(state = previewTraining, onCreatePlan = {})
    }
}

@Preview
@Composable
private fun HomeContentRestDayPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state =
                HomeUiState(
                    isLoading = false,
                    todaysWorkout = TodaysWorkoutUi.Rest(planName = "Full body", nextTrainingDay = DayOfWeek.WEDNESDAY),
                ),
            onCreatePlan = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentNoPlanPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state = HomeUiState(isLoading = false, todaysWorkout = TodaysWorkoutUi.NoActivePlan),
            onCreatePlan = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentStorageErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(state = HomeUiState(isLoading = false, storageError = true), onCreatePlan = {})
    }
}
