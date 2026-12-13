package com.katarem.yourvitality.ui.workout.editor

import com.katarem.yourvitality.domain.workout.DeletePlanResult
import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import com.katarem.yourvitality.ui.workout.FakeWorkoutPlanRepository
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DayToggled
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DeleteConfirmed
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DeleteDismissed
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DeleteRequested
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.EditCancelled
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.EditRequested
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseAdded
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseNameChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseRepsChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseSetsChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseUsesWeightChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseWeightChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.NameChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.Save
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutPlanEditorViewModelTest {
    private val fullBody =
        WorkoutPlan(
            id = 1,
            name = "Full body",
            days =
                listOf(
                    TrainingDay(
                        DayOfWeek.MONDAY,
                        listOf(
                            Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(62.5)),
                            Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight),
                        ),
                    ),
                ),
        )
    private val upperBody =
        WorkoutPlan(
            id = 2,
            name = "Upper body",
            days =
                listOf(
                    TrainingDay(DayOfWeek.MONDAY, listOf(Exercise("Bench press", 4, 8, ExerciseLoad.Weighted(40.0)))),
                ),
        )

    private val fridayDay =
        TrainingDay(DayOfWeek.FRIDAY, listOf(Exercise("Plank", sets = 3, reps = 1, load = ExerciseLoad.Bodyweight)))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun newPlanStartsEmptyInEditModeAndCannotBeDeleted() =
        runTest {
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = FakeWorkoutPlanRepository())
            advanceUntilIdle()

            assertEquals(WorkoutPlanEditorUiState(isNew = true, isEditing = true), viewModel.state.value)
        }

    @Test
    fun invalidFormSavesNothingAndShowsTheErrors() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = repository)
            advanceUntilIdle()

            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertEquals(0, repository.savedPlans.size)
            val state = viewModel.state.value
            assertEquals(WorkoutFieldError.REQUIRED, state.errors.name)
            assertTrue(state.errors.noTrainingDays)
            assertTrue(state.isEditing)
        }

    @Test
    fun validNewPlanIsSavedOnceAndShownInViewMode() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = repository)
            advanceUntilIdle()

            viewModel.fillFullBody()
            viewModel.onEvent(Save)
            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    WorkoutPlan(
                        id = 0,
                        name = "Full body",
                        days =
                            listOf(
                                TrainingDay(
                                    DayOfWeek.MONDAY,
                                    listOf(
                                        Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0)),
                                        Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight),
                                    ),
                                ),
                            ),
                    ),
                ),
                repository.savedPlans,
            )
            val state = viewModel.state.value
            assertFalse(state.isEditing)
            assertFalse(state.isSaving)
            assertFalse(state.isNew)
            assertFalse(state.isDiscarded || state.isDeleted || state.notFound)
            assertEquals(
                WorkoutPlanDetailsUi(
                    name = "Full body",
                    isActive = true,
                    days =
                        persistentListOf(
                            TrainingDayDetailsUi(
                                DayOfWeek.MONDAY,
                                persistentListOf(
                                    ExerciseDetailsUi("Squat", sets = 4, reps = 8, weightKg = 60.0),
                                    ExerciseDetailsUi("Push-up", sets = 3, reps = 15, weightKg = null),
                                ),
                            ),
                        ),
                ),
                state.details,
            )
            assertFalse(state.canDelete)
        }

    @Test
    fun newExerciseRowDefaultsToThreeSetsOfTenRepsWithoutWeight() =
        runTest {
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = FakeWorkoutPlanRepository())

            viewModel.onEvent(DayToggled(DayOfWeek.TUESDAY))
            viewModel.onEvent(ExerciseAdded(DayOfWeek.TUESDAY))

            val row =
                viewModel.state.value.days
                    .single()
                    .exercises
                    .single()
            assertEquals(
                ExerciseDraft(rowId = row.rowId, name = "", sets = "3", reps = "10", usesWeight = false, weightKg = ""),
                row,
            )
        }

    @Test
    fun turningUsesWeightOffClearsTheWeight() =
        runTest {
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = FakeWorkoutPlanRepository())
            viewModel.onEvent(DayToggled(DayOfWeek.MONDAY))
            viewModel.onEvent(ExerciseAdded(DayOfWeek.MONDAY))
            val rowId = viewModel.singleRow().rowId

            viewModel.onEvent(ExerciseUsesWeightChanged(rowId, usesWeight = true))
            viewModel.onEvent(ExerciseWeightChanged(rowId, "60"))
            viewModel.onEvent(ExerciseUsesWeightChanged(rowId, usesWeight = false))

            assertFalse(viewModel.singleRow().usesWeight)
            assertEquals("", viewModel.singleRow().weightKg)
        }

    @Test
    fun unselectingADayDropsItsExercises() =
        runTest {
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = FakeWorkoutPlanRepository())
            viewModel.onEvent(DayToggled(DayOfWeek.FRIDAY))
            viewModel.onEvent(DayToggled(DayOfWeek.MONDAY))
            viewModel.onEvent(ExerciseAdded(DayOfWeek.FRIDAY))

            viewModel.onEvent(DayToggled(DayOfWeek.FRIDAY))
            viewModel.onEvent(DayToggled(DayOfWeek.FRIDAY))

            assertEquals(
                listOf(TrainingDayDraft(DayOfWeek.MONDAY), TrainingDayDraft(DayOfWeek.FRIDAY)),
                viewModel.state.value.days,
            )
        }

    @Test
    fun editingAFieldClearsItsError() =
        runTest {
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = FakeWorkoutPlanRepository())
            advanceUntilIdle()
            viewModel.onEvent(DayToggled(DayOfWeek.MONDAY))
            viewModel.onEvent(ExerciseAdded(DayOfWeek.MONDAY))
            val rowId = viewModel.singleRow().rowId
            viewModel.onEvent(ExerciseSetsChanged(rowId, "0"))
            viewModel.onEvent(Save)

            viewModel.onEvent(NameChanged("Legs"))
            viewModel.onEvent(ExerciseSetsChanged(rowId, "4"))

            val errors = viewModel.state.value.errors
            assertNull(errors.name)
            assertEquals(ExerciseFieldErrors(name = WorkoutFieldError.REQUIRED), errors.exercises[rowId])
        }

    @Test
    fun existingPlanStartsInViewModeWithItsDetails() =
        runTest {
            val unordered = fullBody.copy(days = listOf(fridayDay) + fullBody.days)
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(unordered), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isEditing)
            assertFalse(state.isNew)
            assertFalse(state.isLoading)
            assertEquals(
                WorkoutPlanDetailsUi(
                    name = "Full body",
                    isActive = true,
                    days =
                        persistentListOf(
                            TrainingDayDetailsUi(
                                DayOfWeek.MONDAY,
                                persistentListOf(
                                    ExerciseDetailsUi("Squat", sets = 4, reps = 8, weightKg = 62.5),
                                    ExerciseDetailsUi("Push-up", sets = 3, reps = 15, weightKg = null),
                                ),
                            ),
                            TrainingDayDetailsUi(
                                DayOfWeek.FRIDAY,
                                persistentListOf(ExerciseDetailsUi("Plank", sets = 3, reps = 1, weightKg = null)),
                            ),
                        ),
                ),
                state.details,
            )
            assertEquals("", state.name)
            assertTrue(state.days.isEmpty())
        }

    @Test
    fun editFillsTheFormFromTheStoredPlan() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            viewModel.onEvent(EditRequested)

            val state = viewModel.state.value
            assertTrue(state.isEditing)
            assertEquals("Full body", state.name)
            val rows = state.days.single().exercises
            assertEquals(DayOfWeek.MONDAY, state.days.single().dayOfWeek)
            assertEquals(listOf("Squat", "Push-up"), rows.map { it.name })
            assertEquals(listOf("4", "3"), rows.map { it.sets })
            assertEquals(listOf("8", "15"), rows.map { it.reps })
            assertEquals(listOf(true, false), rows.map { it.usesWeight })
            assertEquals(listOf("62.5", ""), rows.map { it.weightKg })
        }

    @Test
    fun savingAnEditKeepsTheIdAndReturnsToViewModeWithTheNewValues() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()
            viewModel.onEvent(EditRequested)
            val squatRow =
                viewModel.state.value.days
                    .single()
                    .exercises
                    .first()

            viewModel.onEvent(ExerciseRepsChanged(squatRow.rowId, "10"))
            viewModel.onEvent(Save)

            // The view shows the saved values as soon as the save returns, before storage emits again.
            repository.holdEmissions = true
            advanceUntilIdle()
            val squat =
                fullBody.days
                    .single()
                    .exercises
                    .first()
            val expectedDay =
                fullBody.days.single().let {
                    it.copy(
                        exercises =
                            listOf(squat.copy(reps = 10)) + it.exercises.drop(1),
                    )
                }
            assertEquals(listOf(fullBody.copy(days = listOf(expectedDay))), repository.savedPlans)
            val state = viewModel.state.value
            assertFalse(state.isEditing)
            assertFalse(state.isDeleted || state.notFound || state.isDiscarded)
            assertEquals<List<ExerciseDetailsUi>?>(
                listOf(
                    ExerciseDetailsUi("Squat", sets = 4, reps = 10, weightKg = 62.5),
                    ExerciseDetailsUi("Push-up", 3, 15, null),
                ),
                state.details
                    ?.days
                    ?.single()
                    ?.exercises,
            )
            assertTrue(state.details?.isActive == true)
            assertTrue(state.canDelete)
        }

    @Test
    fun newPlanSavedTwiceUpdatesTheSamePlan() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = repository)
            advanceUntilIdle()
            viewModel.fillFullBody()
            viewModel.onEvent(Save)
            advanceUntilIdle()

            viewModel.onEvent(EditRequested)
            assertEquals("Full body", viewModel.state.value.name)
            viewModel.onEvent(NameChanged("Full body A"))
            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertEquals(listOf(0L, 1L), repository.savedPlans.map { it.id })
            assertEquals(
                listOf("Full body A"),
                repository.stored.value.plans
                    .map { it.name },
            )
            assertEquals(
                "Full body A",
                viewModel.state.value.details
                    ?.name,
            )
            assertFalse(viewModel.state.value.isEditing)
        }

    @Test
    fun savingANewPlanNextToAnotherNeverShowsTheOnlyPlanNotice() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(upperBody), activePlanId = 2))
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = repository)
            val states = mutableListOf<WorkoutPlanEditorUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.toList(states) }
            advanceUntilIdle()

            viewModel.fillFullBody()
            viewModel.onEvent(Save)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isEditing)
            assertTrue(state.canDelete)
            assertFalse(state.details?.isActive == true)
            assertEquals(emptyList(), states.filter { !it.isNew && !it.isEditing && !it.isLoading && !it.canDelete })
        }

    @Test
    fun cancellingAnEditDiscardsTheChangesAndReturnsToViewMode() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()
            val detailsBefore = viewModel.state.value.details
            viewModel.onEvent(EditRequested)
            val squatRow =
                viewModel.state.value.days
                    .single()
                    .exercises
                    .first()
            viewModel.onEvent(NameChanged("Changed"))
            viewModel.onEvent(ExerciseRepsChanged(squatRow.rowId, "12"))

            viewModel.onEvent(EditCancelled)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isEditing)
            assertFalse(state.isDiscarded)
            assertEquals(0, repository.savedPlans.size)
            assertEquals(detailsBefore, state.details)

            viewModel.onEvent(EditRequested)
            assertEquals("Full body", viewModel.state.value.name)
            assertEquals(
                "8",
                viewModel.state.value.days
                    .single()
                    .exercises
                    .first()
                    .reps,
            )
        }

    @Test
    fun cancellingANewPlanDiscardsItWithoutSaving() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = repository)
            advanceUntilIdle()
            viewModel.onEvent(NameChanged("Legs"))

            viewModel.onEvent(EditCancelled)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isDiscarded)
            assertEquals(0, repository.savedPlans.size)
        }

    @Test
    fun storageUpdatesWhileEditingKeepTheTypedInput() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()
            viewModel.onEvent(EditRequested)
            viewModel.onEvent(NameChanged("Typed"))

            repository.setActive(2)
            advanceUntilIdle()

            assertEquals("Typed", viewModel.state.value.name)
            assertTrue(viewModel.state.value.isEditing)
            assertFalse(
                viewModel.state.value.details
                    ?.isActive == true,
            )
        }

    @Test
    fun viewFollowsTheActivePlan() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 2, repository = repository)
            advanceUntilIdle()
            assertFalse(
                viewModel.state.value.details
                    ?.isActive == true,
            )

            repository.setActive(2)
            advanceUntilIdle()

            assertTrue(
                viewModel.state.value.details
                    ?.isActive == true,
            )
        }

    @Test
    fun deleteIsIgnoredInEditMode() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()
            viewModel.onEvent(EditRequested)

            viewModel.onEvent(DeleteRequested)
            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertEquals(emptyList(), repository.deletedIds)
            assertFalse(viewModel.state.value.isDeleted)
        }

    @Test
    fun onlyPlanCannotBeDeleted() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.canDelete)
            viewModel.onEvent(DeleteRequested)
            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertEquals(emptyList(), repository.deletedIds)
            assertFalse(viewModel.state.value.isDeleted)
        }

    @Test
    fun deletingNeedsConfirmation() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.canDelete)

            viewModel.onEvent(DeleteRequested)
            assertTrue(viewModel.state.value.isDeleteConfirmationVisible)
            viewModel.onEvent(DeleteDismissed)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
            assertEquals(emptyList(), repository.deletedIds)

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(1L), repository.deletedIds)
            assertTrue(viewModel.state.value.isDeleted)
            assertFalse(viewModel.state.value.isDeleteConfirmationVisible)
        }

    @Test
    fun onlyPlanNoticeNeverShowsWhileLoadingOrLeavingAfterADelete() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            val states = mutableListOf<WorkoutPlanEditorUiState>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.toList(states) }
            advanceUntilIdle()

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isDeleted)
            val showingOnlyPlanNotice = states.filter { !it.isNew && !it.isEditing && !it.isLoading && !it.canDelete }
            assertEquals(emptyList(), showingOnlyPlanNotice)
        }

    @Test
    fun lastPlanResultFromStorageDisablesDeleteWithoutLeaving() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            repository.forcedDeleteResult = DeletePlanResult.LAST_PLAN
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.canDelete)
            assertFalse(state.isDeleted)
            assertFalse(state.isSaving)
        }

    @Test
    fun saveFailureShowsStorageError() =
        runTest {
            val repository = FakeWorkoutPlanRepository()
            repository.failOnSave = true
            val viewModel = WorkoutPlanEditorViewModel(planId = null, repository = repository)
            advanceUntilIdle()

            viewModel.fillFullBody()
            viewModel.onEvent(Save)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertFalse(state.isSaving)
            assertTrue(state.isEditing)
            assertEquals("Full body", state.name)
        }

    @Test
    fun storageErrorIsClearedWhenAnEditIsCancelledOrStarted() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            repository.failOnSave = true
            viewModel.onEvent(EditRequested)
            viewModel.onEvent(NameChanged("Changed"))
            viewModel.onEvent(Save)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.storageError)

            viewModel.onEvent(EditCancelled)
            assertFalse(viewModel.state.value.isEditing)
            assertFalse(viewModel.state.value.storageError)

            repository.failOnDelete = true
            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.storageError)

            viewModel.onEvent(EditRequested)
            assertTrue(viewModel.state.value.isEditing)
            assertFalse(viewModel.state.value.storageError)
        }

    @Test
    fun deleteFailureShowsStorageError() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, upperBody), activePlanId = 1))
            repository.failOnDelete = true
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            viewModel.onEvent(DeleteRequested)
            viewModel.onEvent(DeleteConfirmed)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.storageError)
            assertFalse(viewModel.state.value.isDeleted)
        }

    @Test
    fun readFailureOfAnExistingPlanKeepsTheFormClosed() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody), activePlanId = 1))
            repository.failOnRead = true
            val viewModel = WorkoutPlanEditorViewModel(planId = 1, repository = repository)
            advanceUntilIdle()

            viewModel.onEvent(EditRequested)
            viewModel.onEvent(Save)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.storageError)
            assertTrue(viewModel.state.value.isLoading)
            assertFalse(viewModel.state.value.isEditing)
            assertEquals(0, repository.savedPlans.size)
        }

    @Test
    fun unknownPlanIdIsReportedAsNotFound() =
        runTest {
            val repository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody), activePlanId = 1))
            val viewModel = WorkoutPlanEditorViewModel(planId = 42, repository = repository)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.notFound)
            assertFalse(viewModel.state.value.isLoading)
        }

    private fun WorkoutPlanEditorViewModel.singleRow(): ExerciseDraft =
        state.value.days
            .single()
            .exercises
            .single()

    /** Types "Full body" on Monday: Squat 4 x 8 with 60 kg and Push-up 3 x 15 bodyweight. */
    private fun WorkoutPlanEditorViewModel.fillFullBody() {
        onEvent(NameChanged("Full body"))
        onEvent(DayToggled(DayOfWeek.MONDAY))
        onEvent(ExerciseAdded(DayOfWeek.MONDAY))
        onEvent(ExerciseAdded(DayOfWeek.MONDAY))
        val (squat, pushUp) =
            state.value.days
                .single()
                .exercises
        onEvent(ExerciseNameChanged(squat.rowId, "Squat"))
        onEvent(ExerciseSetsChanged(squat.rowId, "4"))
        onEvent(ExerciseRepsChanged(squat.rowId, "8"))
        onEvent(ExerciseUsesWeightChanged(squat.rowId, usesWeight = true))
        onEvent(ExerciseWeightChanged(squat.rowId, "60"))
        onEvent(ExerciseNameChanged(pushUp.rowId, "Push-up"))
        onEvent(ExerciseSetsChanged(pushUp.rowId, "3"))
        onEvent(ExerciseRepsChanged(pushUp.rowId, "15"))
    }
}
