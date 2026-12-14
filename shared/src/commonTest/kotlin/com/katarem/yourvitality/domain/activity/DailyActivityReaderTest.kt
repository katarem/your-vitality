package com.katarem.yourvitality.domain.activity

import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import com.katarem.yourvitality.ui.workout.FakeWorkoutCompletionRepository
import com.katarem.yourvitality.ui.workout.FakeWorkoutPlanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DailyActivityReaderTest {
    private val monday = LocalDate(2027, 1, 4)
    private val tuesday = LocalDate(2027, 1, 5)
    private val on = StepTrackingSettings(enabled = true, dailyGoal = 8_000)
    private val plans =
        FakeWorkoutPlanRepository(
            WorkoutPlans(
                plans =
                    listOf(
                        WorkoutPlan(
                            id = 1,
                            name = "Full body",
                            days =
                                listOf(
                                    TrainingDay(
                                        DayOfWeek.MONDAY,
                                        listOf(
                                            Exercise("Squat", 4, 8, ExerciseLoad.Weighted(60.0)),
                                            Exercise("Push-up", 3, 15, ExerciseLoad.Bodyweight),
                                        ),
                                    ),
                                ),
                        ),
                    ),
                activePlanId = 1,
            ),
        )

    @Test
    fun whileTrackingIsOffThereIsNoMeasuredActivity() =
        runTest {
            val fixture = StepTrackingFixture(stepsRepository = FakeDailyStepsRepository(mapOf(monday to 5_000)))
            val reader = fixture.activityReader(plans, FakeWorkoutCompletionRepository(setOf(monday)))

            assertNull(reader.activityOn(monday).first())
        }

    @Test
    fun aCompletedTrainingDayAddsTheSetsOfTheActivePlansDayForThatWeekday() =
        runTest {
            val fixture =
                StepTrackingFixture(settings = on, stepsRepository = FakeDailyStepsRepository(mapOf(monday to 5_000)))
            val reader = fixture.activityReader(plans, FakeWorkoutCompletionRepository(setOf(monday)))

            assertEquals(DailyActivity(steps = 5_000, workoutSets = 7), reader.activityOn(monday).first())
        }

    @Test
    fun aDayWithoutACompletionOrWithoutATrainingDayAddsNoSets() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)

            assertEquals(
                DailyActivity(steps = 0, workoutSets = 0),
                fixture.activityReader(plans, FakeWorkoutCompletionRepository()).activityOn(monday).first(),
            )
            // Tuesday is not a training day of the active plan, even if it was marked as done.
            assertEquals(
                DailyActivity(steps = 0, workoutSets = 0),
                fixture
                    .activityReader(
                        plans,
                        FakeWorkoutCompletionRepository(setOf(tuesday)),
                    ).activityOn(tuesday)
                    .first(),
            )
        }
}
