package com.katarem.yourvitality.data.workout

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.sqlite.SQLiteException
import com.katarem.yourvitality.domain.workout.DeletePlanResult
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import kotlinx.coroutines.flow.Flow

/**
 * Plans with their days and exercises. Every write that touches several rows runs in one transaction,
 * which also keeps exactly one plan active once any plan exists.
 * Room needs one function per SQL statement, so the transactions are built from many small primitives.
 */
@Suppress("TooManyFunctions")
@Dao
abstract class WorkoutPlanDao {
    @Transaction
    @Query("SELECT * FROM workout_plans ORDER BY id")
    abstract fun observePlans(): Flow<List<PlanWithDays>>

    /**
     * Inserts a new plan (id `0`), active only if no plan is active yet, or replaces an existing plan's
     * name, days and exercises keeping its id, creation time and active status. Returns the plan id.
     */
    @Transaction
    open suspend fun savePlan(
        plan: WorkoutPlan,
        nowEpochMs: Long,
    ): Long {
        val planId =
            if (plan.id == NEW_PLAN_ID) {
                insertPlan(
                    WorkoutPlanEntity(
                        name = plan.name,
                        isActive = !hasActivePlan(),
                        createdAtEpochMs = nowEpochMs,
                        updatedAtEpochMs = nowEpochMs,
                    ),
                )
            } else {
                // Rolls the transaction back; surfaces as a storage error instead of orphan rows.
                if (updatePlan(plan.id, plan.name, nowEpochMs) == 0) {
                    throw SQLiteException("Workout plan ${plan.id} does not exist")
                }
                // Cascades to the exercises of the removed days.
                deleteTrainingDays(plan.id)
                plan.id
            }
        plan.days.forEach { day ->
            val trainingDayId = insertTrainingDay(day.toEntity(planId))
            insertExercises(
                day.exercises.mapIndexed {
                    position,
                    exercise,
                    ->
                    exercise.toEntity(trainingDayId, position)
                },
            )
        }
        return planId
    }

    /** Refuses to delete the last plan; deleting the active plan activates the most recently updated one left. */
    @Transaction
    open suspend fun deletePlan(planId: Long): DeletePlanResult {
        val plan = findPlan(planId)
        return when {
            plan == null -> {
                DeletePlanResult.NOT_FOUND
            }

            countPlans() <= 1 -> {
                DeletePlanResult.LAST_PLAN
            }

            else -> {
                deletePlanById(planId)
                if (plan.isActive) activateMostRecentlyUpdatedPlan()
                DeletePlanResult.DELETED
            }
        }
    }

    /** Makes [planId] the only active plan; an unknown id leaves the current active plan untouched. */
    @Transaction
    open suspend fun setActive(planId: Long) {
        if (findPlan(planId) != null) activateOnly(planId)
    }

    @Insert
    protected abstract suspend fun insertPlan(plan: WorkoutPlanEntity): Long

    @Insert
    protected abstract suspend fun insertTrainingDay(day: TrainingDayEntity): Long

    @Insert
    protected abstract suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Query("UPDATE workout_plans SET name = :name, updated_at_epoch_ms = :updatedAtEpochMs WHERE id = :planId")
    protected abstract suspend fun updatePlan(
        planId: Long,
        name: String,
        updatedAtEpochMs: Long,
    ): Int

    @Query("SELECT * FROM workout_plans WHERE id = :planId")
    protected abstract suspend fun findPlan(planId: Long): WorkoutPlanEntity?

    @Query("SELECT COUNT(*) FROM workout_plans")
    protected abstract suspend fun countPlans(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM workout_plans WHERE is_active = 1)")
    protected abstract suspend fun hasActivePlan(): Boolean

    @Query("DELETE FROM training_days WHERE plan_id = :planId")
    protected abstract suspend fun deleteTrainingDays(planId: Long)

    @Query("DELETE FROM workout_plans WHERE id = :planId")
    protected abstract suspend fun deletePlanById(planId: Long)

    // Ties on the update time go to the highest id, i.e. the most recently created plan.
    @Query(
        "UPDATE workout_plans SET is_active = 1 WHERE id = " +
            "(SELECT id FROM workout_plans ORDER BY updated_at_epoch_ms DESC, id DESC LIMIT 1)",
    )
    protected abstract suspend fun activateMostRecentlyUpdatedPlan()

    @Query("UPDATE workout_plans SET is_active = (id = :planId)")
    protected abstract suspend fun activateOnly(planId: Long)

    private companion object {
        const val NEW_PLAN_ID = 0L
    }
}
