package com.katarem.yourvitality.ui.workout.list

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.DayOfWeek

data class WorkoutPlansUiState(
    val isLoading: Boolean = true,
    val plans: ImmutableList<WorkoutPlanSummaryUi> = persistentListOf(),
    val storageError: Boolean = false,
)

/** One plan of the list; [trainingDays] are ordered Monday to Sunday. */
data class WorkoutPlanSummaryUi(
    val id: Long,
    val name: String,
    val trainingDays: ImmutableList<DayOfWeek>,
    val exerciseCount: Int,
    val isActive: Boolean,
)
