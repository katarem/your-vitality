package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

object TodaysWorkoutResolver {
    private const val DAYS_PER_WEEK = 7

    /**
     * Resolves [today] (already in the user's time zone) against the active plan. On a rest day the next
     * training weekday is searched forward, wrapping from Sunday to Monday. An active plan without
     * training days cannot be saved through the editor, so it is treated as having no active plan.
     */
    fun resolve(
        plans: WorkoutPlans,
        today: LocalDate,
    ): TodaysWorkout {
        val plan = plans.activePlan ?: return TodaysWorkout.NoActivePlan
        val todaysDay = plan.days.firstOrNull { it.dayOfWeek == today.dayOfWeek }
        val nextTrainingDay = plan.nextTrainingDayAfter(today.dayOfWeek)
        return when {
            todaysDay != null -> TodaysWorkout.Training(planName = plan.name, day = todaysDay)
            nextTrainingDay != null -> TodaysWorkout.Rest(planName = plan.name, nextTrainingDay = nextTrainingDay)
            else -> TodaysWorkout.NoActivePlan
        }
    }

    private fun WorkoutPlan.nextTrainingDayAfter(dayOfWeek: DayOfWeek): DayOfWeek? {
        val trainingWeekdays = days.map { it.dayOfWeek }.toSet()
        return (1 until DAYS_PER_WEEK)
            .map { offset -> dayOfWeek.plusDays(offset) }
            .firstOrNull { it in trainingWeekdays }
    }

    private fun DayOfWeek.plusDays(days: Int): DayOfWeek = DayOfWeek((isoDayNumber - 1 + days) % DAYS_PER_WEEK + 1)
}
