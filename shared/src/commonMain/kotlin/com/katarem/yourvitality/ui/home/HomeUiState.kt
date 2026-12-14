package com.katarem.yourvitality.ui.home

import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.workout.TrainingDayProgress
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/**
 * [todaysWorkout] is `null` while loading or when the plans or completions could not be read ([storageError]);
 * [progress] is `null` in those cases too and while there is no active plan. [completionSaveError] says the last
 * "Mark as done" or "Undo" could not be saved. [todaysCalories] is `null` while loading or when the meal log could not
 * be read ([caloriesStorageError]).
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val todaysWorkout: TodaysWorkoutUi? = null,
    val progress: WorkoutProgressUi? = null,
    val storageError: Boolean = false,
    val completionSaveError: Boolean = false,
    val todaysCalories: TodaysCaloriesUi? = null,
    val caloriesStorageError: Boolean = false,
)

/** Today's calorie balance; [date] is today, the day the "Log meal" button logs into. */
data class TodaysCaloriesUi(
    val date: LocalDate,
    val summary: DailyCalorieSummary,
)

sealed interface TodaysWorkoutUi {
    /** No plan exists yet: Home invites the user to create one. */
    data object NoActivePlan : TodaysWorkoutUi

    /** [isCompleted] says the user already marked today's workout as done. */
    data class Training(
        val planName: String,
        val exercises: ImmutableList<TodaysExerciseUi>,
        val isCompleted: Boolean = false,
    ) : TodaysWorkoutUi

    data class Rest(
        val planName: String,
        val nextTrainingDay: DayOfWeek,
    ) : TodaysWorkoutUi
}

/** [weightKg] is the formatted weight (`"62.5"`), or `null` for a bodyweight exercise. */
data class TodaysExerciseUi(
    val name: String,
    val sets: Int,
    val reps: Int,
    val weightKg: String?,
)

/** The active plan's streak and the status of its training days in the current week (Monday to Sunday). */
data class WorkoutProgressUi(
    val streakDays: Int,
    val thisWeek: ImmutableList<TrainingDayProgress>,
)
