package com.katarem.yourvitality.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TodaysWorkout
import com.katarem.yourvitality.domain.workout.TodaysWorkoutResolver
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.ui.workout.formatWeightKg
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock

/**
 * Shows today's workout of the active plan and today's calorie balance, where "today" is the date in the user's
 * current time zone. Both are recomputed whenever their data change and whenever the screen is resumed
 * ([onScreenResumed]), so reopening the app on another day or in another time zone shows that day. A midnight
 * passing while Home stays visible is not picked up. The streak is still a placeholder.
 */
class HomeViewModel(
    private val repository: WorkoutPlanRepository,
    private val mealLogRepository: MealLogRepository,
    private val profileRepository: UserProfileRepository,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    // Only emits when the date actually changes, so resuming on the same day does not recompute anything.
    private val today = MutableStateFlow(currentDate())

    init {
        observeTodaysWorkout()
        observeTodaysCalories()
    }

    /** Called each time Home becomes visible again (tab re-entry, app back from background). */
    fun onScreenResumed() {
        today.value = currentDate()
    }

    private fun observeTodaysWorkout() {
        viewModelScope.launch {
            combine(repository.plans, today) { plans, date -> TodaysWorkoutResolver.resolve(plans, date).toUi() }
                .catch { error ->
                    if (error !is IOException) throw error
                    mutableState.update { it.copy(isLoading = false, todaysWorkout = null, storageError = true) }
                }.collect { todaysWorkout ->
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

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTodaysCalories() {
        viewModelScope.launch {
            today
                .flatMapLatest { date ->
                    combine(mealLogRepository.entriesOn(date), profileRepository.profile) { entries, profile ->
                        TodaysCaloriesUi(date = date, summary = DailyCalorieSummary.of(entries, profile, date))
                    }
                }.catch { error ->
                    if (error !is IOException) throw error
                    mutableState.update { it.copy(todaysCalories = null, caloriesStorageError = true) }
                }.collect { todaysCalories ->
                    mutableState.update { it.copy(todaysCalories = todaysCalories, caloriesStorageError = false) }
                }
        }
    }

    private fun currentDate(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date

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
