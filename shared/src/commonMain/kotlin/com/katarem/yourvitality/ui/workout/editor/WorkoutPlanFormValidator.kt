package com.katarem.yourvitality.ui.workout.editor

import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet

sealed interface WorkoutPlanValidation {
    data class Valid(
        val plan: WorkoutPlan,
    ) : WorkoutPlanValidation

    data class Invalid(
        val errors: WorkoutPlanFormErrors,
    ) : WorkoutPlanValidation
}

/**
 * Validates the raw editor input: names 1-40 characters after trimming, at least one training day,
 * at least one exercise per day, sets 1-20, reps 1-100 and, for weighted exercises, 0.5-500 kg.
 */
object WorkoutPlanFormValidator {
    private const val MAX_NAME_LENGTH = 40
    private val setsRange = 1..20
    private val repsRange = 1..100
    private val weightRangeKg = 0.5..500.0

    fun validate(
        planId: Long,
        name: String,
        days: List<TrainingDayDraft>,
    ): WorkoutPlanValidation {
        val exerciseErrors =
            days
                .flatMap { it.exercises }
                .associate { it.rowId to it.errors() }
                .filterValues { it.hasErrors }
        val errors =
            WorkoutPlanFormErrors(
                name = nameError(name),
                noTrainingDays = days.isEmpty(),
                daysWithoutExercises = days.filter { it.exercises.isEmpty() }.map { it.dayOfWeek }.toImmutableSet(),
                exercises = exerciseErrors.toImmutableMap(),
            )
        if (errors.hasErrors) return WorkoutPlanValidation.Invalid(errors)
        return WorkoutPlanValidation.Valid(
            WorkoutPlan(
                id = planId,
                name = name.trim(),
                days =
                    days
                        .sortedBy { it.dayOfWeek }
                        .map { day -> TrainingDay(day.dayOfWeek, day.exercises.map { it.toExercise() }) },
            ),
        )
    }

    private fun ExerciseDraft.errors(): ExerciseFieldErrors =
        ExerciseFieldErrors(
            name = nameError(name),
            sets = wholeNumberError(sets, setsRange, WorkoutFieldError.SETS_OUT_OF_RANGE),
            reps = wholeNumberError(reps, repsRange, WorkoutFieldError.REPS_OUT_OF_RANGE),
            weightKg = if (usesWeight) weightError(weightKg) else null,
        )

    private fun nameError(text: String): WorkoutFieldError? =
        when {
            text.isBlank() -> WorkoutFieldError.REQUIRED
            text.trim().length > MAX_NAME_LENGTH -> WorkoutFieldError.NAME_TOO_LONG
            else -> null
        }

    private fun wholeNumberError(
        text: String,
        range: IntRange,
        outOfRange: WorkoutFieldError,
    ): WorkoutFieldError? {
        val value = text.trim().toIntOrNull()
        return when {
            text.isBlank() -> WorkoutFieldError.REQUIRED
            value == null -> WorkoutFieldError.INVALID_WHOLE_NUMBER
            value !in range -> outOfRange
            else -> null
        }
    }

    private fun weightError(text: String): WorkoutFieldError? {
        val value = parseDecimal(text)
        return when {
            text.isBlank() -> WorkoutFieldError.REQUIRED
            value == null -> WorkoutFieldError.INVALID_NUMBER
            value !in weightRangeKg -> WorkoutFieldError.WEIGHT_OUT_OF_RANGE
            else -> null
        }
    }

    /** Called only for drafts without errors, so every number parses. */
    private fun ExerciseDraft.toExercise(): Exercise =
        Exercise(
            name = name.trim(),
            sets = sets.trim().toInt(),
            reps = reps.trim().toInt(),
            load =
                if (usesWeight) {
                    ExerciseLoad.Weighted(checkNotNull(parseDecimal(weightKg)) { "Weight was validated as a number" })
                } else {
                    ExerciseLoad.Bodyweight
                },
        )

    /** Accepts both `.` and `,` as decimal separator, as Spanish keyboards type a comma. */
    private fun parseDecimal(text: String): Double? =
        text
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it.isFinite() }
}
