package com.katarem.yourvitality.domain.profile

import kotlinx.datetime.LocalDate

/** Body data needed to compute the daily calorie target. Age is derived from [birthDate]. */
data class UserProfile(
    val birthDate: LocalDate,
    val sex: Sex,
    val weightKg: Double,
    val heightCm: Double,
    val activityLevel: ActivityLevel,
    val goal: WeightGoal,
)
