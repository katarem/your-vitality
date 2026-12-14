package com.katarem.yourvitality.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.workout.TrainingDayProgress
import com.katarem.yourvitality.domain.workout.TrainingDayStatus
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

private val previewProgress =
    WorkoutProgressUi(
        streakDays = 4,
        thisWeek =
            persistentListOf(
                TrainingDayProgress(LocalDate(2027, 1, 4), TrainingDayStatus.DONE),
                TrainingDayProgress(LocalDate(2027, 1, 6), TrainingDayStatus.MISSED),
                TrainingDayProgress(LocalDate(2027, 1, 8), TrainingDayStatus.PENDING),
            ),
    )

private val previewTraining =
    HomeUiState(
        isLoading = false,
        progress = previewProgress,
        todaysWorkout =
            TodaysWorkoutUi.Training(
                planName = "Full body",
                exercises =
                    persistentListOf(
                        TodaysExerciseUi(name = "Squat", sets = 4, reps = 8, weightKg = "60"),
                        TodaysExerciseUi(name = "Push-up", sets = 3, reps = 15, weightKg = null),
                    ),
            ),
        todaysCalories =
            TodaysCaloriesUi(
                date = LocalDate(2027, 1, 4),
                summary = DailyCalorieSummary(consumedKcal = 650, targetKcal = 1542, remainingKcal = 892),
            ),
    )

@Preview
@Composable
private fun HomeContentTrainingPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state = previewTraining,
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentTrainingDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        HomeContent(
            state = previewTraining,
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentWorkoutDonePreview() {
    val training = previewTraining.todaysWorkout as TodaysWorkoutUi.Training
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state =
                previewTraining.copy(
                    todaysWorkout = training.copy(isCompleted = true),
                    progress = previewProgress.copy(streakDays = 5),
                ),
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
    }
}

@Preview(widthDp = 320)
@Composable
private fun HomeContentSevenTrainingDaysPreview() {
    val week =
        (4..10).map { day ->
            val status =
                when {
                    day < 6 -> TrainingDayStatus.DONE
                    day == 6 -> TrainingDayStatus.MISSED
                    else -> TrainingDayStatus.PENDING
                }
            TrainingDayProgress(LocalDate(2027, 1, day), status)
        }
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state = previewTraining.copy(progress = previewProgress.copy(thisWeek = week.toPersistentList())),
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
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
                    progress = previewProgress,
                ),
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentNoPlanPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state =
                HomeUiState(
                    isLoading = false,
                    todaysWorkout = TodaysWorkoutUi.NoActivePlan,
                    todaysCalories =
                        TodaysCaloriesUi(
                            date = LocalDate(2027, 1, 4),
                            summary = DailyCalorieSummary(consumedKcal = 0, targetKcal = null, remainingKcal = null),
                        ),
                ),
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentStorageErrorPreview() {
    YourVitalityTheme(darkTheme = false) {
        HomeContent(
            state = HomeUiState(isLoading = false, storageError = true),
            onCreatePlan = {},
            onLogMeal = {},
            onSetUpProfile = {},
            onMarkWorkoutDone = {},
            onUndoWorkoutDone = {},
        )
    }
}
