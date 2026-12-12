package com.katarem.yourvitality.domain.profile

/** Physical activity level and its multiplier over the basal metabolic rate. */
enum class ActivityLevel(
    val factor: Double,
) {
    SEDENTARY(factor = 1.2),
    LIGHT(factor = 1.375),
    MODERATE(factor = 1.55),
    ACTIVE(factor = 1.725),
    VERY_ACTIVE(factor = 1.9),
}
