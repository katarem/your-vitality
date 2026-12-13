package com.katarem.yourvitality.ui.workout.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.workout.DeletePlanResult
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DayToggled
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DeleteConfirmed
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DeleteDismissed
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.DeleteRequested
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.EditCancelled
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.EditRequested
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseAdded
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseNameChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseRemoved
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseRepsChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseSetsChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseUsesWeightChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseWeightChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.FormEdit
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.NameChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.Save
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException

/**
 * Views and edits a plan. An existing plan ([planId]) opens read-only and switches to edit mode on Edit; a new plan
 * (`null`) opens in edit mode. Save stores the form and returns to view mode on the same screen; Cancel discards it.
 * Storage updates refresh the read-only view but never the form being edited.
 */
class WorkoutPlanEditorViewModel(
    planId: Long?,
    private val repository: WorkoutPlanRepository,
) : ViewModel() {
    private val mutableState =
        MutableStateFlow(
            WorkoutPlanEditorUiState(isNew = planId == null, isEditing = planId == null, isLoading = planId != null),
        )
    val state: StateFlow<WorkoutPlanEditorUiState> = mutableState.asStateFlow()

    /** Id of the plan on this screen; assigned by storage when a new plan is saved for the first time. */
    private var currentPlanId: Long? = planId

    /** Last stored version of this plan, the source of the form when the user taps Edit. */
    private var storedPlan: WorkoutPlan? = null

    private var latestPlans: WorkoutPlans? = null
    private var nextRowId = 0L

    init {
        observePlans()
    }

    fun onEvent(event: WorkoutPlanEditorEvent) {
        when (event) {
            is FormEdit -> {
                onFormEdit(event)
            }

            EditRequested -> {
                startEditing()
            }

            EditCancelled -> {
                cancelEditing()
            }

            Save -> {
                save()
            }

            DeleteRequested -> {
                mutableState.update {
                    it.copy(
                        isDeleteConfirmationVisible = it.canDelete && !it.isEditing,
                    )
                }
            }

            DeleteConfirmed -> {
                confirmDelete()
            }

            DeleteDismissed -> {
                mutableState.update { it.copy(isDeleteConfirmationVisible = false) }
            }
        }
    }

    private fun onFormEdit(event: FormEdit) {
        when (event) {
            is NameChanged -> {
                mutableState.update { it.withName(event.text) }
            }

            is DayToggled -> {
                mutableState.update { it.withDayToggled(event.dayOfWeek) }
            }

            is ExerciseAdded -> {
                mutableState.update { it.withExerciseAdded(event.dayOfWeek, newRowId()) }
            }

            is ExerciseRemoved -> {
                mutableState.update { it.withExerciseRemoved(event.rowId) }
            }

            is ExerciseNameChanged -> {
                updateExercise(event.rowId, { it.copy(name = event.text) }) { it.copy(name = null) }
            }

            is ExerciseSetsChanged -> {
                updateExercise(event.rowId, { it.copy(sets = event.text) }) { it.copy(sets = null) }
            }

            is ExerciseRepsChanged -> {
                updateExercise(event.rowId, { it.copy(reps = event.text) }) { it.copy(reps = null) }
            }

            is ExerciseUsesWeightChanged -> {
                updateExercise(
                    rowId = event.rowId,
                    update = {
                        it.copy(
                            usesWeight = event.usesWeight,
                            weightKg = if (event.usesWeight) it.weightKg else "",
                        )
                    },
                    clearError = { it.copy(weightKg = null) },
                )
            }

            is ExerciseWeightChanged -> {
                updateExercise(event.rowId, { it.copy(weightKg = event.text) }) { it.copy(weightKg = null) }
            }
        }
    }

    private fun observePlans() {
        viewModelScope.launch {
            var isFirstEmission = true
            repository.plans
                .catch { error ->
                    if (error !is IOException) throw error
                    // An existing plan that was never read stays "loading", so it can be neither edited nor deleted.
                    mutableState.update { it.copy(storageError = true) }
                }.collect { plans ->
                    latestPlans = plans
                    val planId = currentPlanId
                    plans.plans.firstOrNull { it.id == planId }?.let { storedPlan = it }
                    mutableState.update { it.withStoredPlans(plans, planId, isFirstEmission) }
                    isFirstEmission = false
                }
        }
    }

    private fun startEditing() {
        val plan = storedPlan
        val current = state.value
        if (plan == null || !current.canStartEditing) return
        mutableState.update { it.withEditingStarted(plan, ::newRowId) }
    }

    private fun cancelEditing() {
        val current = state.value
        if (!current.isEditing || current.isSaving) return
        mutableState.update { it.withEditingCancelled(isStored = currentPlanId != null) }
    }

    private fun updateExercise(
        rowId: Long,
        update: (ExerciseDraft) -> ExerciseDraft,
        clearError: (ExerciseFieldErrors) -> ExerciseFieldErrors,
    ) {
        mutableState.update { it.withExerciseUpdated(rowId, update, clearError) }
    }

    private fun save() {
        val current = state.value
        if (!current.isEditing || current.isSaving || current.isLoading) return
        val planId = currentPlanId ?: NEW_PLAN_ID
        when (val validation = WorkoutPlanFormValidator.validate(planId, current.name, current.days)) {
            is WorkoutPlanValidation.Invalid -> mutableState.update { it.copy(errors = validation.errors) }
            is WorkoutPlanValidation.Valid -> persist(validation.plan)
        }
    }

    // A write failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun persist(plan: WorkoutPlan) {
        mutableState.update { it.copy(errors = WorkoutPlanFormErrors(), isSaving = true, storageError = false) }
        viewModelScope.launch {
            try {
                val saved = plan.copy(id = repository.save(plan))
                currentPlanId = saved.id
                storedPlan = saved
                mutableState.update { it.withSaved(saved, latestPlans) }
            } catch (error: IOException) {
                // Stays in edit mode with the user's input so nothing typed is lost.
                mutableState.update { it.copy(isSaving = false, storageError = true) }
            }
        }
    }

    // A delete failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun confirmDelete() {
        val current = state.value
        mutableState.update { it.copy(isDeleteConfirmationVisible = false) }
        val id = currentPlanId
        if (id == null || !current.canConfirmDelete) return
        mutableState.update { it.copy(isSaving = true, storageError = false) }
        viewModelScope.launch {
            try {
                val result = repository.delete(id)
                mutableState.update { state ->
                    when (result) {
                        DeletePlanResult.DELETED -> state.copy(isSaving = false, isDeleted = true)

                        // Another plan was deleted meanwhile: show the same "only plan" explanation.
                        DeletePlanResult.LAST_PLAN -> state.copy(isSaving = false, canDelete = false)

                        DeletePlanResult.NOT_FOUND -> state.copy(isSaving = false, notFound = true)
                    }
                }
            } catch (error: IOException) {
                mutableState.update { it.copy(isSaving = false, storageError = true) }
            }
        }
    }

    private fun newRowId(): Long = nextRowId++

    private companion object {
        const val NEW_PLAN_ID = 0L
    }
}
