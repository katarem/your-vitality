package com.katarem.yourvitality.domain.activity

import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * The activity measured on a day, for the calorie target. A completion is a date only, so the workout's sets are
 * those of the active plan's training day for that weekday, as the streak judges completions against the active
 * plan. Storage failures propagate as `okio.IOException`.
 */
class DailyActivityReader(
    private val stepTracking: StepTracking,
    private val stepsRepository: DailyStepsRepository,
    private val planRepository: WorkoutPlanRepository,
    private val completionRepository: WorkoutCompletionRepository,
) {
    /** The activity of [date], or `null` while tracking is not active (the target then uses the activity level). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun activityOn(date: LocalDate): Flow<DailyActivity?> =
        stepTracking.status
            .map { it.isActive }
            .distinctUntilChanged()
            .flatMapLatest { active ->
                if (!active) {
                    flowOf(null)
                } else {
                    combine(
                        stepsRepository.stepsOn(date),
                        planRepository.plans,
                        completionRepository.completedDates,
                    ) { steps, plans, completedDates ->
                        DailyActivity(
                            steps = steps,
                            workoutSets = if (date in completedDates) plans.setsOn(date) else 0,
                        )
                    }
                }
            }

    private fun WorkoutPlans.setsOn(date: LocalDate): Int =
        activePlan
            ?.days
            ?.firstOrNull { it.dayOfWeek == date.dayOfWeek }
            ?.exercises
            ?.sumOf { it.sets } ?: 0
}
