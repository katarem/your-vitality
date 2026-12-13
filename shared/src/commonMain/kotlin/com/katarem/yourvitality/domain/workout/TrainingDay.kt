package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DayOfWeek

/** The exercises to perform on [dayOfWeek], in the order the user added them. */
data class TrainingDay(
    val dayOfWeek: DayOfWeek,
    val exercises: List<Exercise>,
)
