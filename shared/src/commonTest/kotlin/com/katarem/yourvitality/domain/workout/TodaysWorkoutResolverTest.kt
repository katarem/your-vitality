package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TodaysWorkoutResolverTest {
    private val squat = Exercise(name = "Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0))
    private val pushUp = Exercise(name = "Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight)
    private val deadlift = Exercise(name = "Deadlift", sets = 3, reps = 5, load = ExerciseLoad.Weighted(100.0))

    private val mondayWednesdayFriday =
        WorkoutPlan(
            id = 1,
            name = "Full body",
            days =
                listOf(
                    TrainingDay(DayOfWeek.MONDAY, listOf(squat, pushUp)),
                    TrainingDay(DayOfWeek.WEDNESDAY, listOf(deadlift)),
                    TrainingDay(DayOfWeek.FRIDAY, listOf(pushUp, squat)),
                ),
        )

    private val mondayOnly =
        WorkoutPlan(
            id = 2,
            name = "Upper body",
            days = listOf(TrainingDay(DayOfWeek.MONDAY, listOf(pushUp))),
        )

    @Test
    fun trainingWeekdayReturnsThatDaysExercisesInOrder() {
        val result = resolve(active = mondayWednesdayFriday, today = LocalDate(2027, 1, 4))

        assertEquals(
            TodaysWorkout.Training(planName = "Full body", day = TrainingDay(DayOfWeek.MONDAY, listOf(squat, pushUp))),
            result,
        )
    }

    @Test
    fun restDayReturnsTheNextTrainingWeekdayOfTheSameWeek() {
        val result = resolve(active = mondayWednesdayFriday, today = LocalDate(2027, 1, 5))

        assertEquals(TodaysWorkout.Rest(planName = "Full body", nextTrainingDay = DayOfWeek.WEDNESDAY), result)
    }

    @Test
    fun restDayAtTheEndOfTheWeekWrapsToMonday() {
        val result = resolve(active = mondayWednesdayFriday, today = LocalDate(2027, 1, 9))

        assertEquals(TodaysWorkout.Rest(planName = "Full body", nextTrainingDay = DayOfWeek.MONDAY), result)
    }

    @Test
    fun singleDayPlanOnAnotherWeekdayReturnsTheSameWeekdayNextWeek() {
        val result = resolve(active = mondayOnly, today = LocalDate(2027, 1, 5))

        assertEquals(TodaysWorkout.Rest(planName = "Upper body", nextTrainingDay = DayOfWeek.MONDAY), result)
    }

    @Test
    fun onlyTheActivePlanIsUsed() {
        val plans = WorkoutPlans(plans = listOf(mondayWednesdayFriday, mondayOnly), activePlanId = mondayOnly.id)

        val result = TodaysWorkoutResolver.resolve(plans, today = LocalDate(2027, 1, 6))

        assertEquals(TodaysWorkout.Rest(planName = "Upper body", nextTrainingDay = DayOfWeek.MONDAY), result)
    }

    @Test
    fun noPlansReturnsNoActivePlan() {
        val result =
            TodaysWorkoutResolver.resolve(
                WorkoutPlans(plans = emptyList(), activePlanId = null),
                LocalDate(2027, 1, 4),
            )

        assertEquals(TodaysWorkout.NoActivePlan, result)
    }

    @Test
    fun activePlanWithoutTrainingDaysReturnsNoActivePlan() {
        val result =
            resolve(active = WorkoutPlan(id = 3, name = "Empty", days = emptyList()), today = LocalDate(2027, 1, 4))

        assertEquals(TodaysWorkout.NoActivePlan, result)
    }

    private fun resolve(
        active: WorkoutPlan,
        today: LocalDate,
    ): TodaysWorkout =
        TodaysWorkoutResolver.resolve(WorkoutPlans(plans = listOf(active), activePlanId = active.id), today)
}
