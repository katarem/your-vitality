package com.katarem.yourvitality.ui.workout.list

import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutPlansViewModelTest {
    private val squat = Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0))
    private val pushUp = Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight)
    private val fullBody =
        WorkoutPlan(
            id = 1,
            name = "Full body",
            days =
                listOf(
                    TrainingDay(DayOfWeek.MONDAY, listOf(squat, pushUp)),
                    TrainingDay(DayOfWeek.FRIDAY, listOf(squat)),
                ),
        )
    private val upperBody =
        WorkoutPlan(id = 2, name = "Upper body", days = listOf(TrainingDay(DayOfWeek.MONDAY, listOf(pushUp))))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun plansAreListedWithTheirDaysExerciseCountAndActiveMark() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlansViewModel(repository)
            advanceUntilIdle()

            assertEquals(
                WorkoutPlansUiState(
                    isLoading = false,
                    plans =
                        persistentListOf(
                            WorkoutPlanSummaryUi(
                                id = 1,
                                name = "Full body",
                                trainingDays = persistentListOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
                                exerciseCount = 3,
                                isActive = true,
                            ),
                            WorkoutPlanSummaryUi(
                                id = 2,
                                name = "Upper body",
                                trainingDays = persistentListOf(DayOfWeek.MONDAY),
                                exerciseCount = 1,
                                isActive = false,
                            ),
                        ),
                ),
                viewModel.state.value,
            )
        }

    @Test
    fun noPlansIsAnEmptyListOnceLoaded() =
        runTest {
            val viewModel = WorkoutPlansViewModel(FakeWorkoutPlanRepository())
            assertTrue(viewModel.state.value.isLoading)

            advanceUntilIdle()

            assertEquals(WorkoutPlansUiState(isLoading = false), viewModel.state.value)
        }

    @Test
    fun setActiveIsForwardedOnceAndTheListFollows() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlansViewModel(repository)
            advanceUntilIdle()

            viewModel.onSetActive(2)
            advanceUntilIdle()

            assertEquals(listOf(2L), repository.setActiveIds)
            assertEquals(
                listOf(false, true),
                viewModel.state.value.plans
                    .map { it.isActive },
            )
        }

    @Test
    fun readFailureShowsStorageError() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            repository.failOnRead = true
            val viewModel = WorkoutPlansViewModel(repository)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.storageError)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun successfulSetActiveDoesNotHideAReadFailure() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            repository.failOnRead = true
            val viewModel = WorkoutPlansViewModel(repository)
            advanceUntilIdle()

            viewModel.onSetActive(2)
            advanceUntilIdle()

            assertEquals(listOf(2L), repository.setActiveIds)
            assertTrue(viewModel.state.value.storageError)
        }

    @Test
    fun successfulSetActiveClearsAPreviousWriteFailure() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            repository.failOnSetActive = true
            val viewModel = WorkoutPlansViewModel(repository)
            advanceUntilIdle()
            viewModel.onSetActive(2)
            advanceUntilIdle()

            repository.failOnSetActive = false
            viewModel.onSetActive(2)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.storageError)
        }

    @Test
    fun setActiveFailureShowsStorageError() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            repository.failOnSetActive = true
            val viewModel = WorkoutPlansViewModel(repository)
            advanceUntilIdle()

            viewModel.onSetActive(2)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.storageError)
            assertEquals(
                listOf(true, false),
                viewModel.state.value.plans
                    .map { it.isActive },
            )
        }
}
