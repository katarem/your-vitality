package com.katarem.yourvitality.ui.home

import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import kotlinx.collections.immutable.ImmutableList
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/**
 * [todaysWorkout] is `null` while loading or when the plans could not be read ([storageError]); [todaysCalories]
 * is `null` while loading or when the meal log could not be read ([caloriesStorageError]).
 */
data class HomeUiState(
    val streakDays: Int = 0,
    val isLoading: Boolean = true,
    val todaysWorkout: TodaysWorkoutUi? = null,
    val storageError: Boolean = false,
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

    data class Training(
        val planName: String,
        val exercises: ImmutableList<TodaysExerciseUi>,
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
