package com.katarem.yourvitality.domain.activity

/** Activity measured on one day: the steps counted and the sets of the workout completed (0 if none). */
data class DailyActivity(
    val steps: Int,
    val workoutSets: Int,
)
