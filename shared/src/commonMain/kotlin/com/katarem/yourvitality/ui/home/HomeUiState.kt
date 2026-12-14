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
 * be read ([caloriesStorageError]). [todaysSteps] is `null` while step counting is off, loading or when the steps
 * could not be read ([stepsStorageError]).
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val todaysWorkout: TodaysWorkoutUi? = null,
    val progress: WorkoutProgressUi? = null,
    val storageError: Boolean = false,
    val completionSaveError: Boolean = false,
    val todaysCalories: TodaysCaloriesUi? = null,
    val caloriesStorageError: Boolean = false,
    val todaysSteps: TodaysStepsUi? = null,
    val stepsStorageError: Boolean = false,
)

sealed interface TodaysStepsUi {
    /** Steps counted today against the daily goal. */
    data class Counting(
        val steps: Int,
        val goal: Int,
    ) : TodaysStepsUi {
        /** Share of the goal reached, from 0 to 1. */
        val progress: Float
            get() = (steps.toFloat() / goal).coerceIn(0f, 1f)
    }

    /** Step counting is on but the phone does not let the app read the steps (permission revoked or no sensor). */
    data object Blocked : TodaysStepsUi
}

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
