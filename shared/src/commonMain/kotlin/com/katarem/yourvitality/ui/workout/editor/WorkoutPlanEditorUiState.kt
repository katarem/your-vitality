package com.katarem.yourvitality.ui.workout.editor

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.datetime.DayOfWeek

/**
 * Plan screen state: a stored plan is shown read-only ([details]) until the user taps Edit; while [isEditing]
 * the form fields ([name], [days], [errors], with [days] Monday to Sunday) hold the user's unsaved input.
 * A new plan starts in edit mode. [canDelete] is `false` for a new plan and while this is the only plan, which
 * must be kept. [isDeleted], [notFound] and [isDiscarded] (a new plan cancelled) tell the screen to leave.
 */
data class WorkoutPlanEditorUiState(
    val name: String = "",
    val days: ImmutableList<TrainingDayDraft> = persistentListOf(),
    val errors: WorkoutPlanFormErrors = WorkoutPlanFormErrors(),
    val isNew: Boolean = true,
    val isEditing: Boolean = true,
    val details: WorkoutPlanDetailsUi? = null,
    val canDelete: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isDeleteConfirmationVisible: Boolean = false,
    val isDeleted: Boolean = false,
    val isDiscarded: Boolean = false,
    val storageError: Boolean = false,
    val notFound: Boolean = false,
)

data class TrainingDayDraft(
    val dayOfWeek: DayOfWeek,
    val exercises: ImmutableList<ExerciseDraft> = persistentListOf(),
)

/**
 * One exercise row with the raw input. [rowId] identifies the row while editing (list keys, errors);
 * it is not stored. [weightKg] is only meaningful when [usesWeight] is on.
 */
data class ExerciseDraft(
    val rowId: Long,
    val name: String = "",
    val sets: String = DEFAULT_SETS,
    val reps: String = DEFAULT_REPS,
    val usesWeight: Boolean = false,
    val weightKg: String = "",
) {
    companion object {
        const val DEFAULT_SETS = "3"
        const val DEFAULT_REPS = "10"
    }
}

/** Validation errors of the form; empty collections and `null` fields mean valid. */
data class WorkoutPlanFormErrors(
    val name: WorkoutFieldError? = null,
    val noTrainingDays: Boolean = false,
    val daysWithoutExercises: ImmutableSet<DayOfWeek> = persistentSetOf(),
    val exercises: ImmutableMap<Long, ExerciseFieldErrors> = persistentMapOf(),
) {
    val hasErrors: Boolean
        get() = name != null || noTrainingDays || daysWithoutExercises.isNotEmpty() || exercises.isNotEmpty()
}

data class ExerciseFieldErrors(
    val name: WorkoutFieldError? = null,
    val sets: WorkoutFieldError? = null,
    val reps: WorkoutFieldError? = null,
    val weightKg: WorkoutFieldError? = null,
) {
    val hasErrors: Boolean
        get() = listOf(name, sets, reps, weightKg).any { it != null }
}

enum class WorkoutFieldError {
    REQUIRED,
    NAME_TOO_LONG,
    INVALID_WHOLE_NUMBER,
    INVALID_NUMBER,
    SETS_OUT_OF_RANGE,
    REPS_OUT_OF_RANGE,
    WEIGHT_OUT_OF_RANGE,
}

sealed interface WorkoutPlanEditorEvent {
    /** Edits of the form fields, only meaningful in edit mode. */
    sealed interface FormEdit : WorkoutPlanEditorEvent

    data class NameChanged(
        val text: String,
    ) : FormEdit

    /** Selects or unselects a weekday; unselecting drops its exercises. */
    data class DayToggled(
        val dayOfWeek: DayOfWeek,
    ) : FormEdit

    data class ExerciseAdded(
        val dayOfWeek: DayOfWeek,
    ) : FormEdit

    data class ExerciseRemoved(
        val rowId: Long,
    ) : FormEdit

    data class ExerciseNameChanged(
        val rowId: Long,
        val text: String,
    ) : FormEdit

    data class ExerciseSetsChanged(
        val rowId: Long,
        val text: String,
    ) : FormEdit

    data class ExerciseRepsChanged(
        val rowId: Long,
        val text: String,
    ) : FormEdit

    /** Turning it off clears the typed weight: the exercise becomes bodyweight. */
    data class ExerciseUsesWeightChanged(
        val rowId: Long,
        val usesWeight: Boolean,
    ) : FormEdit

    data class ExerciseWeightChanged(
        val rowId: Long,
        val text: String,
    ) : FormEdit

    /** Switches a stored plan from view mode to edit mode, with the form filled from the stored plan. */
    data object EditRequested : WorkoutPlanEditorEvent

    /** Discards unsaved input: back to view mode, or leaves the screen for a plan never saved. Saves nothing. */
    data object EditCancelled : WorkoutPlanEditorEvent

    /** Saves a valid form and returns to view mode on the same screen. */
    data object Save : WorkoutPlanEditorEvent

    data object DeleteRequested : WorkoutPlanEditorEvent

    data object DeleteConfirmed : WorkoutPlanEditorEvent

    data object DeleteDismissed : WorkoutPlanEditorEvent
}
