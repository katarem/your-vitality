package com.katarem.yourvitality.domain.workout

/** What an exercise is performed with: the user's own body or an external weight. */
sealed interface ExerciseLoad {
    data object Bodyweight : ExerciseLoad

    data class Weighted(
        val kg: Double,
    ) : ExerciseLoad
}
