package com.katarem.yourvitality.domain.reminder

/** What a reminder tells the user: the active plan and how many exercises it has today. */
data class WorkoutReminder(
    val planName: String,
    val exerciseCount: Int,
)
