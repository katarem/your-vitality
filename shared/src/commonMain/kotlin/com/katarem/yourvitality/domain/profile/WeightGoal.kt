package com.katarem.yourvitality.domain.profile

/** Weight goal and the daily calorie adjustment applied on top of the maintenance energy. */
enum class WeightGoal(
    val adjustmentKcal: Int,
) {
    LOSE(adjustmentKcal = -500),
    MAINTAIN(adjustmentKcal = 0),
    GAIN(adjustmentKcal = 300),
}
