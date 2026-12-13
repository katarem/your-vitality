package com.katarem.yourvitality.domain.workout

/**
 * A weekly workout plan. [id] is `0` for a plan that has not been saved yet.
 * [days] has at most one entry per weekday, ordered Monday to Sunday.
 */
data class WorkoutPlan(
    val id: Long,
    val name: String,
    val days: List<TrainingDay>,
)

/** Every saved plan, ordered by creation, and the id of the active one (`null` only while there are none). */
data class WorkoutPlans(
    val plans: List<WorkoutPlan>,
    val activePlanId: Long?,
) {
    val activePlan: WorkoutPlan?
        get() = plans.firstOrNull { it.id == activePlanId }
}
