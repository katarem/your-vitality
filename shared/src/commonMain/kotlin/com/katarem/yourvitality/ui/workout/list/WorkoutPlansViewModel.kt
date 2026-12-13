package com.katarem.yourvitality.ui.workout.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okio.IOException

class WorkoutPlansViewModel(
    private val repository: WorkoutPlanRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(WorkoutPlansUiState())
    val state: StateFlow<WorkoutPlansUiState> = mutableState.asStateFlow()

    // Once reading fails the list is no longer observed, so its error must stay visible whatever writes do.
    private var hasReadFailed = false

    init {
        observePlans()
    }

    // A write failure is surfaced to the user through storageError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    fun onSetActive(planId: Long) {
        viewModelScope.launch {
            try {
                repository.setActive(planId)
                if (!hasReadFailed) mutableState.update { it.copy(storageError = false) }
            } catch (error: IOException) {
                mutableState.update { it.copy(storageError = true) }
            }
        }
    }

    private fun observePlans() {
        viewModelScope.launch {
            repository.plans
                .catch { error ->
                    if (error !is IOException) throw error
                    hasReadFailed = true
                    mutableState.update { it.copy(isLoading = false, storageError = true) }
                }.collect { plans ->
                    mutableState.update { it.copy(isLoading = false, plans = plans.toSummaries()) }
                }
        }
    }

    private fun WorkoutPlans.toSummaries() =
        plans
            .map { plan ->
                WorkoutPlanSummaryUi(
                    id = plan.id,
                    name = plan.name,
                    trainingDays = plan.days.map { it.dayOfWeek }.toImmutableList(),
                    exerciseCount = plan.days.sumOf { it.exercises.size },
                    isActive = plan.id == activePlanId,
                )
            }.toImmutableList()
}
