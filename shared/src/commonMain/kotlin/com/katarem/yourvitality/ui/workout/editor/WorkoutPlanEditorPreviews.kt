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
        isEditing = true,
        canDelete = true,
    )

private val previewViewState =
    WorkoutPlanEditorUiState(
        isNew = false,
        isEditing = false,
        canDelete = true,
        details =
            WorkoutPlanDetailsUi(
                name = "Full body",
                isActive = true,
                days =
                    persistentListOf(
                        TrainingDayDetailsUi(
                            dayOfWeek = DayOfWeek.MONDAY,
                            exercises =
                                persistentListOf(
                                    ExerciseDetailsUi(name = "Squat", sets = 4, reps = 8, weightKg = 60.0),
                                    ExerciseDetailsUi(name = "Push-up", sets = 3, reps = 15, weightKg = null),
                                ),
                        ),
                        TrainingDayDetailsUi(
                            dayOfWeek = DayOfWeek.THURSDAY,
                            exercises =
                                persistentListOf(
                                    ExerciseDetailsUi(name = "Lunge", sets = 3, reps = 12, weightKg = 12.5),
                                ),
                        ),
                    ),
            ),
    )

@Preview
@Composable
private fun WorkoutPlanViewPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(state = previewViewState, onNavigateUp = {}, onEvent = {})
    }
}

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
private fun WorkoutPlanViewOnlyPlanDarkPreview() {
    YourVitalityTheme(darkTheme = true) {
        WorkoutPlanEditorContent(state = previewViewState.copy(canDelete = false), onNavigateUp = {}, onEvent = {})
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
            state = previewViewState.copy(isDeleteConfirmationVisible = true),
            onNavigateUp = {},
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun WorkoutPlanEditorLoadingPreview() {
    YourVitalityTheme(darkTheme = false) {
        WorkoutPlanEditorContent(
            state =
                WorkoutPlanEditorUiState(
                    isNew = false,
                    isEditing = false,
                    isLoading = true,
                ),
            onNavigateUp = {
            },
            onEvent = {},
        )
    }
}
