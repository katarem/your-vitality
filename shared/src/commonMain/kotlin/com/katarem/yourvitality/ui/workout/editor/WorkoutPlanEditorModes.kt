package com.katarem.yourvitality.ui.workout.editor

import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.collections.immutable.persistentListOf

/*
 * Pure transitions between the view and edit modes of the plan screen, and the read-only projection of storage.
 */

/**
 * Applies a storage emission to the stored plan [planId] (`null` while a new plan is not saved yet): refreshes
 * [WorkoutPlanEditorUiState.details] and `canDelete` in one update, so the "only plan" notice never shows for a frame.
 * `canDelete` is frozen while saving or deleting and once deleted: the plan disappearing after its own delete must
 * not flash that notice while the screen leaves. A plan missing on the first emission is [notFound]. The form is
 * never touched, so an emission cannot overwrite what the user is typing.
 */
internal fun WorkoutPlanEditorUiState.withStoredPlans(
    plans: WorkoutPlans,
    planId: Long?,
    isFirstEmission: Boolean,
): WorkoutPlanEditorUiState {
    val plan = planId?.let { id -> plans.plans.firstOrNull { it.id == id } }
    return when {
        planId == null -> {
            this
        }

        plan == null -> {
            if (isFirstEmission) copy(isLoading = false, notFound = true) else this
        }

        else -> {
            copy(
                isLoading = false,
                details = plan.toDetailsUi(isActive = plans.activePlanId == plan.id),
                canDelete = if (isSaving || isDeleted) canDelete else canDelete(plans, plan.id),
            )
        }
    }
}

/** Edit is offered in view mode once the stored plan is shown and nothing is being written. */
internal val WorkoutPlanEditorUiState.canStartEditing: Boolean
    get() = !isEditing && !(isLoading || isSaving) && details != null

/** Delete is honoured only in view mode, for a deletable plan, and once at a time. */
internal val WorkoutPlanEditorUiState.canConfirmDelete: Boolean
    get() = !isEditing && canDelete && !isSaving

/**
 * Edit mode with the form filled from the stored [plan]; rows get fresh ids from [newRowId]. A storage error left
 * by an earlier action in view mode belongs to that action, so it is cleared.
 */
internal fun WorkoutPlanEditorUiState.withEditingStarted(
    plan: WorkoutPlan,
    newRowId: () -> Long,
): WorkoutPlanEditorUiState =
    withPlan(plan, newRowId).copy(
        isEditing = true,
        errors = WorkoutPlanFormErrors(),
        isDeleteConfirmationVisible = false,
        storageError = false,
    )

/**
 * Discards the form: back to view mode, or [WorkoutPlanEditorUiState.isDiscarded] for a plan never saved. A failed
 * save of the discarded changes no longer applies, so its storage error is cleared.
 */
internal fun WorkoutPlanEditorUiState.withEditingCancelled(isStored: Boolean): WorkoutPlanEditorUiState =
    if (isStored) withoutForm().copy(isEditing = false, storageError = false) else copy(isDiscarded = true)

/**
 * Back to view mode right after [saved] was stored, showing its values at once instead of waiting for storage to
 * emit. The active flag and `canDelete` follow the repository rules from the last emission [latestPlans]
 * (a new plan becomes active when no plan is active; deletable when another plan exists).
 */
internal fun WorkoutPlanEditorUiState.withSaved(
    saved: WorkoutPlan,
    latestPlans: WorkoutPlans?,
): WorkoutPlanEditorUiState {
    val activePlanId = latestPlans?.activePlanId
    return withoutForm().copy(
        isNew = false,
        isEditing = false,
        isSaving = false,
        details = saved.toDetailsUi(isActive = activePlanId == null || activePlanId == saved.id),
        canDelete = latestPlans?.plans.orEmpty().any { it.id != saved.id },
    )
}

private fun WorkoutPlanEditorUiState.withoutForm(): WorkoutPlanEditorUiState =
    copy(name = "", days = persistentListOf(), errors = WorkoutPlanFormErrors())

/** The last remaining plan must be kept so Home always has an active plan. */
private fun canDelete(
    plans: WorkoutPlans,
    planId: Long,
): Boolean = plans.plans.size > 1 && plans.plans.any { it.id == planId }
