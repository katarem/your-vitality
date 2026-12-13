package com.katarem.yourvitality.ui.workout

import com.katarem.yourvitality.domain.workout.DeletePlanResult
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import okio.IOException

/**
 * In-memory repository that records every call. It follows the real active-plan rules closely enough for
 * ViewModel tests; set the `fail*` flags to make the next calls throw a storage error.
 */
class FakeWorkoutPlanRepository(
    initial: WorkoutPlans = WorkoutPlans(plans = emptyList(), activePlanId = null),
) : WorkoutPlanRepository {
    val stored = MutableStateFlow(initial)
    val savedPlans = mutableListOf<WorkoutPlan>()
    val deletedIds = mutableListOf<Long>()
    val setActiveIds = mutableListOf<Long>()

    var failOnRead = false
    var failOnSave = false
    var failOnDelete = false
    var failOnSetActive = false

    /** While `true`, changes to [stored] are not emitted by [plans] (simulates storage that has not emitted yet). */
    var holdEmissions = false

    /** When set, [delete] returns it without touching the stored plans. */
    var forcedDeleteResult: DeletePlanResult? = null

    override val plans: Flow<WorkoutPlans> =
        flow {
            if (failOnRead) throw IOException("read failed")
            stored.collect { if (!holdEmissions) emit(it) }
        }

    override suspend fun save(plan: WorkoutPlan): Long {
        if (failOnSave) throw IOException("save failed")
        savedPlans += plan
        val current = stored.value
        val id = if (plan.id == 0L) (current.plans.maxOfOrNull { it.id } ?: 0L) + 1 else plan.id
        val saved = plan.copy(id = id)
        val plans = if (plan.id == 0L) current.plans + saved else current.plans.map { if (it.id == id) saved else it }
        stored.value = WorkoutPlans(plans = plans, activePlanId = current.activePlanId ?: id)
        return id
    }

    override suspend fun delete(planId: Long): DeletePlanResult {
        if (failOnDelete) throw IOException("delete failed")
        deletedIds += planId
        forcedDeleteResult?.let { return it }
        val current = stored.value
        return when {
            current.plans.none { it.id == planId } -> {
                DeletePlanResult.NOT_FOUND
            }

            current.plans.size <= 1 -> {
                DeletePlanResult.LAST_PLAN
            }

            else -> {
                val remaining = current.plans.filterNot { it.id == planId }
                val activeId = if (current.activePlanId == planId) remaining.last().id else current.activePlanId
                stored.value = WorkoutPlans(plans = remaining, activePlanId = activeId)
                DeletePlanResult.DELETED
            }
        }
    }

    override suspend fun setActive(planId: Long) {
        if (failOnSetActive) throw IOException("setActive failed")
        setActiveIds += planId
        val current = stored.value
        if (current.plans.any { it.id == planId }) stored.value = current.copy(activePlanId = planId)
    }
}
