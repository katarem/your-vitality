package com.katarem.yourvitality.data.workout

import androidx.sqlite.SQLiteException
import com.katarem.yourvitality.domain.workout.DeletePlanResult
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import okio.IOException
import kotlin.time.Clock

/**
 * Room-backed plans. SQLite failures are rethrown as [IOException] so callers handle storage errors
 * the same way for every repository. Room runs queries on its configured query dispatcher (main-safe).
 */
class RoomWorkoutPlanRepository(
    private val dao: WorkoutPlanDao,
    private val clock: Clock,
) : WorkoutPlanRepository {
    override val plans: Flow<WorkoutPlans> =
        dao
            .observePlans()
            .map { it.toWorkoutPlans() }
            .catch { error -> throw if (error is SQLiteException) error.toStorageError() else error }

    override suspend fun save(plan: WorkoutPlan): Long =
        storageCall {
            dao.savePlan(plan, clock.now().toEpochMilliseconds())
        }

    override suspend fun delete(planId: Long): DeletePlanResult = storageCall { dao.deletePlan(planId) }

    override suspend fun setActive(planId: Long) = storageCall { dao.setActive(planId) }

    private inline fun <T> storageCall(block: () -> T): T =
        try {
            block()
        } catch (error: SQLiteException) {
            throw error.toStorageError()
        }

    private fun SQLiteException.toStorageError(): IOException =
        IOException("Workout plan storage failed: $message", this)
}
