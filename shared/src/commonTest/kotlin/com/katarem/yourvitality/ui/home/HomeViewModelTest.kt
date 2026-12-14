package com.katarem.yourvitality.ui.home

import com.katarem.yourvitality.domain.activity.FakeDailyStepsRepository
import com.katarem.yourvitality.domain.activity.StepTrackingFixture
import com.katarem.yourvitality.domain.activity.StepTrackingSettings
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.TrainingDayProgress
import com.katarem.yourvitality.domain.workout.TrainingDayStatus
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.ui.meal.FakeMealLogRepository
import com.katarem.yourvitality.ui.meal.FakeUserProfileRepository
import com.katarem.yourvitality.ui.workout.FakeWorkoutCompletionRepository
import com.katarem.yourvitality.ui.workout.FakeWorkoutPlanRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val squat = Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0))
    private val pushUp = Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight)
    private val lunge = Exercise("Lunge", sets = 3, reps = 12, load = ExerciseLoad.Weighted(12.5))
    private val fullBody =
        WorkoutPlan(
            id = 1,
            name = "Full body",
            days =
                listOf(
                    TrainingDay(DayOfWeek.MONDAY, listOf(squat, pushUp)),
                    TrainingDay(DayOfWeek.TUESDAY, listOf(lunge)),
                    TrainingDay(DayOfWeek.THURSDAY, listOf(pushUp)),
                ),
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateIsLoadingWithNoStreak() =
        runTest {
            val viewModel = createViewModel(FakeWorkoutPlanRepository())

            assertEquals(HomeUiState(isLoading = true), viewModel.state.value)
        }

    @Test
    fun trainingDayShowsWeightedAndBodyweightExercisesInOrder() =
        runTest {
            val viewModel = createViewModel(repositoryWith(fullBody))
            advanceUntilIdle()

            assertEquals(
                HomeUiState(
                    isLoading = false,
                    todaysWorkout =
                        TodaysWorkoutUi.Training(
                            planName = "Full body",
                            exercises =
                                persistentListOf(
                                    TodaysExerciseUi(name = "Squat", sets = 4, reps = 8, weightKg = "60"),
                                    TodaysExerciseUi(name = "Push-up", sets = 3, reps = 15, weightKg = null),
                                ),
                        ),
                    progress =
                        WorkoutProgressUi(
                            streakDays = 0,
                            thisWeek =
                                persistentListOf(
                                    TrainingDayProgress(LocalDate(2027, 1, 4), TrainingDayStatus.PENDING),
                                    TrainingDayProgress(LocalDate(2027, 1, 5), TrainingDayStatus.PENDING),
                                    TrainingDayProgress(LocalDate(2027, 1, 7), TrainingDayStatus.PENDING),
                                ),
                        ),
                    todaysCalories =
                        TodaysCaloriesUi(
                            date = LocalDate(2027, 1, 4),
                            summary = DailyCalorieSummary(consumedKcal = 0, targetKcal = null, remainingKcal = null),
                        ),
                ),
                viewModel.state.value,
            )
        }

    @Test
    fun restDayShowsTheNextTrainingWeekday() =
        runTest {
            // Wednesday 2027-01-06 10:00 in Madrid.
            val viewModel = createViewModel(repositoryWith(fullBody), now = Instant.parse("2027-01-06T09:00:00Z"))
            advanceUntilIdle()

            assertEquals(
                TodaysWorkoutUi.Rest(planName = "Full body", nextTrainingDay = DayOfWeek.THURSDAY),
                viewModel.state.value.todaysWorkout,
            )
        }

    @Test
    fun noPlanAsksToCreateOneAndHidesTheProgress() =
        runTest {
            val viewModel = createViewModel(FakeWorkoutPlanRepository())
            advanceUntilIdle()

            assertEquals(TodaysWorkoutUi.NoActivePlan, viewModel.state.value.todaysWorkout)
            assertNull(viewModel.state.value.progress)
        }

    @Test
    fun todayIsTheDateInTheUsersTimeZone() =
        runTest {
            // 23:30 on Monday in UTC is already 00:30 on Tuesday in Madrid.
            val lateMonday = Instant.parse("2027-01-04T23:30:00Z")
            val madrid =
                createViewModel(repositoryWith(fullBody), now = lateMonday, timeZone = TimeZone.of("Europe/Madrid"))
            val utc = createViewModel(repositoryWith(fullBody), now = lateMonday, timeZone = TimeZone.UTC)
            advanceUntilIdle()

            val tuesday = TodaysExerciseUi(name = "Lunge", sets = 3, reps = 12, weightKg = "12.5")
            assertEquals(
                TodaysWorkoutUi.Training("Full body", persistentListOf(tuesday)),
                madrid.state.value.todaysWorkout,
            )
            assertEquals(
                listOf("Squat", "Push-up"),
                (utc.state.value.todaysWorkout as TodaysWorkoutUi.Training).exercises.map { it.name },
            )
        }

    @Test
    fun followsTheActivePlanWhenPlansChange() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            repository.save(fullBody.copy(id = 0))
            advanceUntilIdle()
            assertEquals("Full body", (viewModel.state.value.todaysWorkout as TodaysWorkoutUi.Training).planName)

            val upperBody =
                WorkoutPlan(
                    id = 0,
                    name = "Upper body",
                    days =
                        listOf(
                            TrainingDay(
                                DayOfWeek.MONDAY,
                                listOf(Exercise("Bench press", 4, 8, ExerciseLoad.Weighted(40.0))),
                            ),
                        ),
                )
            val upperBodyId = repository.save(upperBody)
            repository.setActive(upperBodyId)
            advanceUntilIdle()

            assertEquals(
                TodaysWorkoutUi.Training(
                    planName = "Upper body",
                    exercises =
                        persistentListOf(
                            TodaysExerciseUi(name = "Bench press", sets = 4, reps = 8, weightKg = "40"),
                        ),
                ),
                viewModel.state.value.todaysWorkout,
            )
        }

    @Test
    fun readFailureShowsStorageErrorAndHidesTheProgress() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            repository.failOnRead = true
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertNull(state.todaysWorkout)
            assertNull(state.progress)
        }

    @Test
    fun completionsReadFailureShowsStorageError() =
        runTest {
            val completions = FakeWorkoutCompletionRepository().apply { failOnRead = true }
            val viewModel = createViewModel(repositoryWith(fullBody), completionRepository = completions)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertNull(state.todaysWorkout)
            assertNull(state.progress)
        }

    @Test
    fun theWorkoutCardRecoversOnTheNextResumeAfterAReadFailure() =
        runTest {
            val completions = FakeWorkoutCompletionRepository().apply { failOnRead = true }
            val viewModel = createViewModel(repositoryWith(fullBody), completionRepository = completions)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.storageError)

            completions.failOnRead = false
            viewModel.onScreenResumed()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.storageError)
            assertEquals(listOf("Squat", "Push-up"), viewModel.exerciseNames())
            assertEquals(0, state.progress?.streakDays)
        }

    @Test
    fun resumingHomeClearsAFailedSaveError() =
        runTest {
            val completions = FakeWorkoutCompletionRepository().apply { failOnWrite = true }
            val viewModel = createViewModel(repositoryWith(fullBody), completionRepository = completions)
            advanceUntilIdle()
            viewModel.onMarkWorkoutDone()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.completionSaveError)

            viewModel.onScreenResumed()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.completionSaveError)
        }

    @Test
    fun markingTheWorkoutDoneRecordsTodayAndUpdatesTheCardTheStreakAndTheWeek() =
        runTest {
            val completions = FakeWorkoutCompletionRepository()
            val viewModel = createViewModel(repositoryWith(fullBody), completionRepository = completions)
            advanceUntilIdle()
            assertFalse(viewModel.training().isCompleted)

            viewModel.onMarkWorkoutDone()
            advanceUntilIdle()

            assertEquals(setOf(LocalDate(2027, 1, 4)), completions.stored.value)
            assertTrue(viewModel.training().isCompleted)
            val progress = viewModel.state.value.progress
            assertEquals(1, progress?.streakDays)
            assertEquals(TrainingDayStatus.DONE, progress?.thisWeek?.first()?.status)
        }

    @Test
    fun undoForgetsTodaysCompletion() =
        runTest {
            val completions = FakeWorkoutCompletionRepository(setOf(LocalDate(2027, 1, 4)))
            val viewModel = createViewModel(repositoryWith(fullBody), completionRepository = completions)
            advanceUntilIdle()
            assertTrue(viewModel.training().isCompleted)

            viewModel.onUndoWorkoutDone()
            advanceUntilIdle()

            assertEquals(emptySet(), completions.stored.value)
            assertFalse(viewModel.training().isCompleted)
            assertEquals(
                0,
                viewModel.state.value.progress
                    ?.streakDays,
            )
        }

    @Test
    fun aFailedSaveShowsAnErrorUntilTheNextSaveSucceeds() =
        runTest {
            val completions = FakeWorkoutCompletionRepository().apply { failOnWrite = true }
            val viewModel = createViewModel(repositoryWith(fullBody), completionRepository = completions)
            advanceUntilIdle()

            viewModel.onMarkWorkoutDone()
            advanceUntilIdle()
            assertTrue(viewModel.state.value.completionSaveError)
            assertFalse(viewModel.training().isCompleted)

            completions.failOnWrite = false
            viewModel.onMarkWorkoutDone()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.completionSaveError)
            assertTrue(viewModel.training().isCompleted)
        }

    @Test
    fun theStreakCountsCompletedTrainingDaysBackFromToday() =
        runTest {
            // Today is Monday 2027-01-11 (pending); last week's Monday, Tuesday and Thursday were completed.
            val completions =
                FakeWorkoutCompletionRepository(
                    setOf(LocalDate(2027, 1, 4), LocalDate(2027, 1, 5), LocalDate(2027, 1, 7)),
                )
            val viewModel =
                createViewModel(
                    repositoryWith(fullBody),
                    now = Instant.parse("2027-01-11T09:00:00Z"),
                    completionRepository = completions,
                )
            advanceUntilIdle()

            assertEquals(
                3,
                viewModel.state.value.progress
                    ?.streakDays,
            )
        }

    @Test
    fun aRestDayShowsTheStreakAndTheWeekButNoCompletion() =
        runTest {
            // Wednesday 2027-01-06: Monday done, Tuesday missed, Thursday to come.
            val completions = FakeWorkoutCompletionRepository(setOf(LocalDate(2027, 1, 4)))
            val viewModel =
                createViewModel(
                    repositoryWith(fullBody),
                    now = Instant.parse("2027-01-06T09:00:00Z"),
                    completionRepository = completions,
                )
            advanceUntilIdle()

            assertEquals(
                WorkoutProgressUi(
                    streakDays = 0,
                    thisWeek =
                        persistentListOf(
                            TrainingDayProgress(LocalDate(2027, 1, 4), TrainingDayStatus.DONE),
                            TrainingDayProgress(LocalDate(2027, 1, 5), TrainingDayStatus.MISSED),
                            TrainingDayProgress(LocalDate(2027, 1, 7), TrainingDayStatus.PENDING),
                        ),
                ),
                viewModel.state.value.progress,
            )
            assertTrue(viewModel.state.value.todaysWorkout is TodaysWorkoutUi.Rest)
        }

    @Test
    fun resumingOnANewDayShowsThatDaysWorkout() =
        runTest {
            // Monday 21:00 in Madrid.
            val clock = MutableClock(Instant.parse("2027-01-04T20:00:00Z"))
            val viewModel =
                HomeViewModel(
                    repository = repositoryWith(fullBody),
                    completionRepository = FakeWorkoutCompletionRepository(),
                    mealLogRepository = FakeMealLogRepository(),
                    profileRepository = FakeUserProfileRepository(),
                    stepTracking = StepTrackingFixture().stepTracking,
                    stepsRepository = FakeDailyStepsRepository(),
                    activityReader =
                        StepTrackingFixture().activityReader(
                            FakeWorkoutPlanRepository(),
                            FakeWorkoutCompletionRepository(),
                        ),
                    clock = clock,
                    timeZoneProvider = TimeZoneProvider { TimeZone.of("Europe/Madrid") },
                )
            advanceUntilIdle()
            assertEquals(listOf("Squat", "Push-up"), viewModel.exerciseNames())

            // Tuesday 08:00 in Madrid: nothing changes until Home is resumed.
            clock.now = Instant.parse("2027-01-05T07:00:00Z")
            advanceUntilIdle()
            assertEquals(listOf("Squat", "Push-up"), viewModel.exerciseNames())

            viewModel.onScreenResumed()
            advanceUntilIdle()

            assertEquals(listOf("Lunge"), viewModel.exerciseNames())
        }

    @Test
    fun resumingOnTheSameDayKeepsTheWorkout() =
        runTest {
            val clock = MutableClock(Instant.parse("2027-01-04T09:00:00Z"))
            val viewModel =
                HomeViewModel(
                    repository = repositoryWith(fullBody),
                    completionRepository = FakeWorkoutCompletionRepository(),
                    mealLogRepository = FakeMealLogRepository(),
                    profileRepository = FakeUserProfileRepository(),
                    stepTracking = StepTrackingFixture().stepTracking,
                    stepsRepository = FakeDailyStepsRepository(),
                    activityReader =
                        StepTrackingFixture().activityReader(
                            FakeWorkoutPlanRepository(),
                            FakeWorkoutCompletionRepository(),
                        ),
                    clock = clock,
                    timeZoneProvider = TimeZoneProvider { TimeZone.of("Europe/Madrid") },
                )
            advanceUntilIdle()
            val before = viewModel.state.value

            clock.now = Instant.parse("2027-01-04T22:59:00Z")
            viewModel.onScreenResumed()
            advanceUntilIdle()

            assertEquals(before, viewModel.state.value)
        }

    @Test
    fun todaysCaloriesCompareTheMealsLoggedTodayWithTheProfileTarget() =
        runTest {
            val meals = FakeMealLogRepository(listOf(meal(id = 1, date = LocalDate(2027, 1, 4), kcal = 650)))
            val viewModel =
                createViewModel(
                    FakeWorkoutPlanRepository(),
                    mealLogRepository = meals,
                    profileRepository = FakeUserProfileRepository(FakeUserProfileRepository.referenceProfile),
                )
            advanceUntilIdle()

            assertEquals(
                TodaysCaloriesUi(LocalDate(2027, 1, 4), DailyCalorieSummary(650, 1542, 892)),
                viewModel.state.value.todaysCalories,
            )

            meals.add(meal(id = 0, date = LocalDate(2027, 1, 4), kcal = 120))
            advanceUntilIdle()
            assertEquals(
                DailyCalorieSummary(770, 1542, 772),
                viewModel.state.value.todaysCalories
                    ?.summary,
            )
        }

    @Test
    fun whileStepsAreCountedTodaysTargetAddsTodaysStepsAndCompletedWorkout() =
        runTest {
            val monday = LocalDate(2027, 1, 4)
            val steps =
                StepTrackingFixture(
                    settings = StepTrackingSettings(enabled = true, dailyGoal = 8_000),
                    stepsRepository = FakeDailyStepsRepository(mapOf(monday to 10_000)),
                )
            val viewModel =
                createViewModel(
                    repositoryWith(fullBody),
                    profileRepository = FakeUserProfileRepository(FakeUserProfileRepository.referenceProfile),
                    completionRepository = FakeWorkoutCompletionRepository(setOf(monday)),
                    steps = steps,
                )
            advanceUntilIdle()

            // Sedentary 1542 + 10000 steps (204.435 kcal) + Monday's 7 sets (2.5 × 60 kg × 14/60 h = 35 kcal).
            val summary =
                viewModel.state.value.todaysCalories
                    ?.summary
            assertEquals(1781, summary?.targetKcal)
            assertEquals(DailyCalorieSummary.ActivityBreakdown(1542, 239, 10_000), summary?.activityBreakdown)
            assertEquals(TodaysStepsUi.Counting(steps = 10_000, goal = 8_000), viewModel.state.value.todaysSteps)

            steps.stepsRepository.steps.value = mapOf(monday to 12_000)
            advanceUntilIdle()

            assertEquals(TodaysStepsUi.Counting(steps = 12_000, goal = 8_000), viewModel.state.value.todaysSteps)
            assertEquals(
                1822,
                viewModel.state.value.todaysCalories
                    ?.summary
                    ?.targetKcal,
            )
        }

    @Test
    fun whileStepCountingIsOffThereIsNoStepsCardAndTheTargetUsesTheActivityLevel() =
        runTest {
            val viewModel =
                createViewModel(
                    repositoryWith(fullBody),
                    profileRepository = FakeUserProfileRepository(FakeUserProfileRepository.referenceProfile),
                    completionRepository = FakeWorkoutCompletionRepository(setOf(LocalDate(2027, 1, 4))),
                )
            advanceUntilIdle()

            assertNull(viewModel.state.value.todaysSteps)
            assertEquals(
                DailyCalorieSummary(0, 1542, 1542),
                viewModel.state.value.todaysCalories
                    ?.summary,
            )
        }

    @Test
    fun aRevokedPermissionShowsTheBlockedStepsCardAndResumingReadsItAgain() =
        runTest {
            val steps = StepTrackingFixture(settings = StepTrackingSettings(enabled = true, dailyGoal = 8_000))
            steps.permission.granted = false
            val viewModel = createViewModel(repositoryWith(fullBody), steps = steps)
            advanceUntilIdle()

            assertEquals(TodaysStepsUi.Blocked, viewModel.state.value.todaysSteps)

            steps.permission.granted = true
            viewModel.onScreenResumed()
            advanceUntilIdle()

            assertEquals(TodaysStepsUi.Counting(steps = 0, goal = 8_000), viewModel.state.value.todaysSteps)
        }

    @Test
    fun stepsThatCannotBeReadShowAnErrorAndRecoverOnTheNextResume() =
        runTest {
            val steps = StepTrackingFixture(settings = StepTrackingSettings(enabled = true, dailyGoal = 8_000))
            steps.stepsRepository.failOnRead = true
            val viewModel = createViewModel(repositoryWith(fullBody), steps = steps)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.stepsStorageError)
            assertNull(viewModel.state.value.todaysSteps)

            steps.stepsRepository.failOnRead = false
            viewModel.onScreenResumed()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.stepsStorageError)
            assertEquals(TodaysStepsUi.Counting(steps = 0, goal = 8_000), viewModel.state.value.todaysSteps)
        }

    @Test
    fun todaysCaloriesWithoutProfileHaveNoTarget() =
        runTest {
            val meals = FakeMealLogRepository(listOf(meal(id = 1, date = LocalDate(2027, 1, 4), kcal = 650)))
            val viewModel = createViewModel(FakeWorkoutPlanRepository(), mealLogRepository = meals)
            advanceUntilIdle()

            assertEquals(
                DailyCalorieSummary(650, null, null),
                viewModel.state.value.todaysCalories
                    ?.summary,
            )
        }

    @Test
    fun todaysCaloriesUseTheDateInTheUsersTimeZone() =
        runTest {
            val meals =
                FakeMealLogRepository(
                    listOf(
                        meal(id = 1, date = LocalDate(2027, 1, 4), kcal = 650),
                        meal(id = 2, date = LocalDate(2027, 1, 5), kcal = 300),
                    ),
                )
            // 23:30 on Monday in UTC is already 00:30 on Tuesday in Madrid.
            val viewModel =
                createViewModel(
                    FakeWorkoutPlanRepository(),
                    now = Instant.parse("2027-01-04T23:30:00Z"),
                    mealLogRepository = meals,
                )
            advanceUntilIdle()

            assertEquals(
                TodaysCaloriesUi(LocalDate(2027, 1, 5), DailyCalorieSummary(300, null, null)),
                viewModel.state.value.todaysCalories,
            )
        }

    @Test
    fun mealLogReadFailureShowsItsOwnStorageErrorAndKeepsTheWorkout() =
        runTest {
            val meals = FakeMealLogRepository().apply { failOnRead = true }
            val viewModel = createViewModel(repositoryWith(fullBody), mealLogRepository = meals)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.caloriesStorageError)
            assertNull(state.todaysCalories)
            assertEquals(false, state.storageError)
            assertEquals(listOf("Squat", "Push-up"), viewModel.exerciseNames())
        }

    @Test
    fun todaysCaloriesRecoverOnTheNextResumeAfterAReadFailure() =
        runTest {
            val meals = FakeMealLogRepository(listOf(meal(id = 1, date = LocalDate(2027, 1, 4), kcal = 650)))
            meals.failOnRead = true
            val viewModel = createViewModel(repositoryWith(fullBody), mealLogRepository = meals)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.caloriesStorageError)

            meals.failOnRead = false
            viewModel.onScreenResumed()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(false, state.caloriesStorageError)
            assertEquals(650, state.todaysCalories?.summary?.consumedKcal)
        }

    private fun meal(
        id: Long,
        date: LocalDate,
        kcal: Int,
    ) = MealEntry(
        id = id,
        date = date,
        mealType = MealType.LUNCH,
        name = "Meal $id",
        kcal = kcal,
        loggedAt = Instant.parse("${date}T12:00:00Z"),
    )

    private fun HomeViewModel.exerciseNames(): List<String> = training().exercises.map { it.name }

    private fun HomeViewModel.training(): TodaysWorkoutUi.Training =
        state.value.todaysWorkout as TodaysWorkoutUi.Training

    private fun repositoryWith(plan: WorkoutPlan) =
        FakeWorkoutPlanRepository(WorkoutPlans(listOf(plan), activePlanId = plan.id))

    private fun createViewModel(
        repository: FakeWorkoutPlanRepository,
        // Monday 2027-01-04 10:00 in Madrid.
        now: Instant = Instant.parse("2027-01-04T09:00:00Z"),
        timeZone: TimeZone = TimeZone.of("Europe/Madrid"),
        mealLogRepository: FakeMealLogRepository = FakeMealLogRepository(),
        profileRepository: FakeUserProfileRepository = FakeUserProfileRepository(),
        completionRepository: FakeWorkoutCompletionRepository = FakeWorkoutCompletionRepository(),
        steps: StepTrackingFixture = StepTrackingFixture(),
    ) = HomeViewModel(
        repository = repository,
        completionRepository = completionRepository,
        mealLogRepository = mealLogRepository,
        profileRepository = profileRepository,
        stepTracking = steps.stepTracking,
        stepsRepository = steps.stepsRepository,
        activityReader = steps.activityReader(repository, completionRepository),
        clock = MutableClock(now),
        timeZoneProvider = TimeZoneProvider { timeZone },
    )

    private class MutableClock(
        var now: Instant,
    ) : Clock {
        override fun now(): Instant = now
    }
}
