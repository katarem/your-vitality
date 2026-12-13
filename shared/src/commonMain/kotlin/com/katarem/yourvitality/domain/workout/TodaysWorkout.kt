package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DayOfWeek

/** What the active plan asks the user to do today. */
sealed interface TodaysWorkout {
    data object NoActivePlan : TodaysWorkout

    data class Training(
        val planName: String,
        val day: TrainingDay,
    ) : TodaysWorkout

    data class Rest(
        val planName: String,
        val nextTrainingDay: DayOfWeek,
    ) : TodaysWorkout
}
