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
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseAdded
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseNameChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseRemoved
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseRepsChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseSetsChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseUsesWeightChanged
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorEvent.ExerciseWeightChanged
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
 * Creates a plan when [planId] is `null`, otherwise edits that plan. The form is filled once from storage;
 * later storage updates only refresh whether the plan can be deleted.
 */
class WorkoutPlanEditorViewModel(
    private val planId: Long?,
    private val repository: WorkoutPlanRepository,
) : ViewModel() {
    private val mutableState =
        MutableStateFlow(WorkoutPlanEditorUiState(isNew = planId == null, isLoading = planId != null))
    val state: StateFlow<WorkoutPlanEditorUiState> = mutableState.asStateFlow()

    private var nextRowId = 0L

    init {
        observePlans()
    }

    fun onEvent(event: WorkoutPlanEditorEvent) {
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
                updateUsesWeight(event.rowId, event.usesWeight)
            }

            is ExerciseWeightChanged -> {
                updateExercise(event.rowId, { it.copy(weightKg = event.text) }) { it.copy(weightKg = null) }
            }

            Save -> {
                save()
            }

            DeleteRequested -> {
                mutableState.update { it.copy(isDeleteConfirmationVisible = it.canDelete) }
            }

            DeleteConfirmed -> {
                confirmDelete()
            }

            DeleteDismissed -> {
                mutableState.update { it.copy(isDeleteConfirmationVisible = false) }
            }
        }
    }

    private fun observePlans() {
        viewModelScope.launch {
            var isFormFilled = planId == null
            repository.plans
                .catch { error ->
                    if (error !is IOException) throw error
                    // An existing plan that could not be read stays "loading" so it cannot be overwritten.
                    mutableState.update { it.copy(isLoading = !isFormFilled, storageError = true) }
                }.collect { plans ->
                    val fillForm = !isFormFilled
                    isFormFilled = true
                    mutableState.update { it.withPlans(plans, fillForm) }
                }
        }
    }

    /**
     * Fills the form (first emission when editing) and refreshes [WorkoutPlanEditorUiState.canDelete] in the same
     * update, so the "only plan" notice never shows for a frame. While saving or deleting, and once done, `canDelete`
     * is frozen: the plan disappearing after its own delete must not flash that notice while the editor leaves.
     */
    private fun WorkoutPlanEditorUiState.withPlans(
        plans: WorkoutPlans,
        fillForm: Boolean,
    ): WorkoutPlanEditorUiState {
        val plan = plans.plans.firstOrNull { it.id == planId }
        return when {
            fillForm && plan == null -> copy(isLoading = false, notFound = true)
            fillForm && plan != null -> withPlan(plan, ::newRowId).copy(canDelete = canDelete(plans))
            isSaving || isSaved || isDeleted -> this
            else -> copy(canDelete = canDelete(plans))
        }
    }

    /** The last remaining plan must be kept so Home always has an active plan. */
    private fun canDelete(plans: WorkoutPlans): Boolean =
        planId != null && plans.plans.size > 1 && plans.plans.any { it.id == planId }

    private fun updateUsesWeight(
        rowId: Long,
        usesWeight: Boolean,
    ) {
        updateExercise(
            rowId = rowId,
            update = { draft ->
                draft.copy(usesWeight = usesWeight, weightKg = if (usesWeight) draft.weightKg else "")
            },
            clearError = { it.copy(weightKg = null) },
        )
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
        if (current.isSaving || current.isLoading) return
        when (val validation = WorkoutPlanFormValidator.validate(planId ?: NEW_PLAN_ID, current.name, current.days)) {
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
                repository.save(plan)
                mutableState.update { it.copy(isSaving = false, isSaved = true) }
            } catch (error: IOException) {
                mutableState.update { it.copy(isSaving = false, storageError = true) }
            }
        }
    }

    // A delete failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun confirmDelete() {
        val current = state.value
        mutableState.update { it.copy(isDeleteConfirmationVisible = false) }
        val id = planId
        if (id == null || !current.canDelete || current.isSaving) return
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
