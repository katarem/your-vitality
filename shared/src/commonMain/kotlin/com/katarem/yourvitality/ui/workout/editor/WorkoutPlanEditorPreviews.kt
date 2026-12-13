package com.katarem.yourvitality.ui.workout.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.katarem.yourvitality.ui.theme.YourVitalityTheme
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.datetime.DayOfWeek

private val previewFilledState =
    WorkoutPlanEditorUiState(
        name = "Full body",
        days =
            persistentListOf(
                TrainingDayDraft(
                    dayOfWeek = DayOfWeek.MONDAY,
                    exercises =
                        persistentListOf(
                            ExerciseDraft(
                                rowId = 0,
                                name = "Squat",
                                sets = "4",
                                reps = "8",
                                usesWeight = true,
                                weightKg = "60",
                            ),
                            ExerciseDraft(rowId = 1, name = "Push-up", sets = "3", reps = "15"),
                        ),
                ),
                TrainingDayDraft(
                    dayOfWeek = DayOfWeek.THURSDAY,
                    exercises = persistentListOf(ExerciseDraft(rowId = 2, name = "Plank", sets = "3", reps = "1")),
                ),
            ),
        isNew = false,
        canDelete = true,
    )

@Preview
@Composable
private fun WorkoutPlanEditorNewPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(state = WorkoutPlanEditorUiState(), onNavigateUp = {}, onEvent = {})
    }
}

@Preview
@Composable
private fun WorkoutPlanEditorFilledPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(state = previewFilledState, onNavigateUp = {}, onEvent = {})
    }
}

@Preview
@Composable
private fun WorkoutPlanEditorOnlyPlanDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        WorkoutPlanEditorContent(state = previewFilledState.copy(canDelete = false), onNavigateUp = {}, onEvent = {})
    }
}

@Preview
@Composable
private fun WorkoutPlanEditorErrorsPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(
            state =
                WorkoutPlanEditorUiState(
                    days =
                        persistentListOf(
                            TrainingDayDraft(
                                dayOfWeek = DayOfWeek.MONDAY,
                                exercises =
                                    persistentListOf(
                                        ExerciseDraft(rowId = 0, sets = "0", reps = "abc", usesWeight = true),
                                    ),
                            ),
                            TrainingDayDraft(dayOfWeek = DayOfWeek.FRIDAY),
                        ),
                    errors =
                        WorkoutPlanFormErrors(
                            name = WorkoutFieldError.REQUIRED,
                            daysWithoutExercises = persistentSetOf(DayOfWeek.FRIDAY),
                            exercises =
                                persistentMapOf(
                                    0L to
                                        ExerciseFieldErrors(
                                            name = WorkoutFieldError.REQUIRED,
                                            sets = WorkoutFieldError.SETS_OUT_OF_RANGE,
                                            reps = WorkoutFieldError.INVALID_WHOLE_NUMBER,
                                            weightKg = WorkoutFieldError.REQUIRED,
                                        ),
                                ),
                        ),
                    storageError = true,
                ),
            onNavigateUp = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutPlanEditorDeleteConfirmationPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(
            state = previewFilledState.copy(isDeleteConfirmationVisible = true),
            onNavigateUp = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutPlanEditorLoadingPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(state = WorkoutPlanEditorUiState(isNew = false, isLoading = true), onNavigateUp = {
        }, onEvent = {})
    }
}
