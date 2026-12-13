package com.katarem.yourvitality.domain.workout

import kotlinx.coroutines.flow.Flow

/**
 * Stores workout plans and keeps exactly one of them active once any exists.
 * Storage failures are reported as `okio.IOException`.
 */
interface WorkoutPlanRepository {
    val plans: Flow<WorkoutPlans>

    /**
     * Inserts the plan when its id is `0` (it becomes active if no plan is active) or replaces the
     * existing plan's name, days and exercises keeping its active status. Returns the plan id.
     */
    suspend fun save(plan: WorkoutPlan): Long

    /** Deletes the plan unless it is the last one; deleting the active plan activates another one. */
    suspend fun delete(planId: Long): DeletePlanResult

    /** Makes [planId] the only active plan; unknown ids are ignored. */
    suspend fun setActive(planId: Long)
}

enum class DeletePlanResult {
    DELETED,

    /** Refused: the user must always keep at least one plan. */
    LAST_PLAN,
    NOT_FOUND,
}
