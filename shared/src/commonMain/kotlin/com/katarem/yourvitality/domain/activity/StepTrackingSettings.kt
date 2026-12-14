package com.katarem.yourvitality.domain.activity

/** Whether the app counts the user's steps, and how many steps a day the user aims for. */
data class StepTrackingSettings(
    val enabled: Boolean,
    val dailyGoal: Int,
) {
    companion object {
        const val MIN_DAILY_GOAL = 1_000
        const val MAX_DAILY_GOAL = 50_000

        /** Off until the user turns it on; 8000 steps is a common daily goal. */
        val DEFAULT = StepTrackingSettings(enabled = false, dailyGoal = 8_000)
    }
}
