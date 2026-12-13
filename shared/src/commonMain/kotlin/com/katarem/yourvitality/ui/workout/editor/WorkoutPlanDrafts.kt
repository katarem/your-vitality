package com.katarem.yourvitality.ui.workout.editor

import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.ui.workout.formatWeightKg
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.datetime.DayOfWeek

/*
 * Pure edits of the editor form. Each edit also clears the validation errors of what it touched,
 * so a message disappears as soon as the user starts fixing it.
 */

/** Fills the form with a stored plan; every exercise row gets a fresh id from [newRowId]. */
internal fun WorkoutPlanEditorUiState.withPlan(
    plan: WorkoutPlan,
    newRowId: () -> Long,
): WorkoutPlanEditorUiState =
    copy(
        name = plan.name,
        days =
            plan.days
                .map { day ->
                    TrainingDayDraft(
                        dayOfWeek = day.dayOfWeek,
                        exercises =
                            day.exercises
                                .map { exercise ->
                                    val load = exercise.load
                                    ExerciseDraft(
                                        rowId = newRowId(),
                                        name = exercise.name,
                                        sets = exercise.sets.toString(),
                                        reps = exercise.reps.toString(),
                                        usesWeight = load is ExerciseLoad.Weighted,
                                        weightKg = if (load is ExerciseLoad.Weighted) formatWeightKg(load.kg) else "",
                                    )
                                }.toImmutableList(),
                    )
                }.toImmutableList(),
        isLoading = false,
    )

internal fun WorkoutPlanEditorUiState.withName(text: String): WorkoutPlanEditorUiState =
    copy(name = text, errors = errors.copy(name = null))

/** Selects the weekday keeping Monday-to-Sunday order, or unselects it dropping its exercises. */
internal fun WorkoutPlanEditorUiState.withDayToggled(dayOfWeek: DayOfWeek): WorkoutPlanEditorUiState {
    val selected = days.firstOrNull { it.dayOfWeek == dayOfWeek }
    val newDays =
        if (selected != null) days - selected else (days + TrainingDayDraft(dayOfWeek)).sortedBy { it.dayOfWeek }
    val droppedRowIds =
        selected
            ?.exercises
            ?.map { it.rowId }
            .orEmpty()
            .toSet()
    return copy(
        days = newDays.toImmutableList(),
        errors =
            errors.copy(
                noTrainingDays = false,
                daysWithoutExercises = (errors.daysWithoutExercises - dayOfWeek).toImmutableSet(),
                exercises = (errors.exercises - droppedRowIds).toImmutableMap(),
            ),
    )
}

internal fun WorkoutPlanEditorUiState.withExerciseAdded(
    dayOfWeek: DayOfWeek,
    rowId: Long,
): WorkoutPlanEditorUiState =
    copy(
        days =
            days
                .map { day ->
                    if (day.dayOfWeek == dayOfWeek) {
                        day.copy(exercises = (day.exercises + ExerciseDraft(rowId = rowId)).toImmutableList())
                    } else {
                        day
                    }
                }.toImmutableList(),
        errors = errors.copy(daysWithoutExercises = (errors.daysWithoutExercises - dayOfWeek).toImmutableSet()),
    )

internal fun WorkoutPlanEditorUiState.withExerciseRemoved(rowId: Long): WorkoutPlanEditorUiState =
    copy(
        days =
            days
                .map { day -> day.copy(exercises = day.exercises.filterNot { it.rowId == rowId }.toImmutableList()) }
                .toImmutableList(),
        errors = errors.copy(exercises = (errors.exercises - rowId).toImmutableMap()),
    )

/** Applies [update] to the row [rowId] and [clearError] to its errors, forgetting them once none is left. */
internal fun WorkoutPlanEditorUiState.withExerciseUpdated(
    rowId: Long,
    update: (ExerciseDraft) -> ExerciseDraft,
    clearError: (ExerciseFieldErrors) -> ExerciseFieldErrors,
): WorkoutPlanEditorUiState {
    val rowErrors = errors.exercises[rowId]?.let(clearError)
    val exerciseErrors =
        if (rowErrors == null ||
            !rowErrors.hasErrors
        ) {
            errors.exercises - rowId
        } else {
            errors.exercises + (rowId to rowErrors)
        }
    return copy(
        days =
            days
                .map { day ->
                    day.copy(
                        exercises =
                            day.exercises
                                .map {
                                    if (it.rowId ==
                                        rowId
                                    ) {
                                        update(it)
                                    } else {
                                        it
                                    }
                                }.toImmutableList(),
                    )
                }.toImmutableList(),
        errors = errors.copy(exercises = exerciseErrors.toImmutableMap()),
    )
}
