package com.katarem.yourvitality.domain.workout

/** One exercise of a training day: every set has the same [reps] and [load]. */
data class Exercise(
    val name: String,
    val sets: Int,
    val reps: Int,
    val load: ExerciseLoad,
)
