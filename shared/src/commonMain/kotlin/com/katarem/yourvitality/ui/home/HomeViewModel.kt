package com.katarem.yourvitality.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TodaysWorkout
import com.katarem.yourvitality.domain.workout.TodaysWorkoutResolver
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.ui.workout.formatWeightKg
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock

/**
 * Shows today's workout of the active plan, where "today" is the date in the user's current time zone.
 * It is recomputed whenever the plans change or Home is opened again; the streak is still a placeholder.
 */
class HomeViewModel(
    private val repository: WorkoutPlanRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    init {
        observeTodaysWorkout()
    }

    private fun observeTodaysWorkout() {
        viewModelScope.launch {
            repository.plans
                .catch { error ->
                    if (error !is IOException) throw error
                    mutableState.update { it.copy(isLoading = false, todaysWorkout = null, storageError = true) }
                }.collect { plans ->
                    val todaysWorkout = TodaysWorkoutResolver.resolve(plans, today()).toUi()
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            todaysWorkout = todaysWorkout,
                            storageError = false,
                        )
                    }
                }
        }
    }

    private fun today(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date

    private fun TodaysWorkout.toUi(): TodaysWorkoutUi =
        when (this) {
            TodaysWorkout.NoActivePlan -> {
                TodaysWorkoutUi.NoActivePlan
            }

            is TodaysWorkout.Rest -> {
                TodaysWorkoutUi.Rest(planName = planName, nextTrainingDay = nextTrainingDay)
            }

            is TodaysWorkout.Training -> {
                TodaysWorkoutUi.Training(
                    planName = planName,
                    exercises =
                        day.exercises
                            .map { exercise ->
                                val load = exercise.load
                                TodaysExerciseUi(
                                    name = exercise.name,
                                    sets = exercise.sets,
                                    reps = exercise.reps,
                                    weightKg = if (load is ExerciseLoad.Weighted) formatWeightKg(load.kg) else null,
                                )
                            }.toImmutableList(),
                )
            }
        }
}
