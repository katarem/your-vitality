package com.katarem.yourvitality.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.activity.DailyActivityReader
import com.katarem.yourvitality.domain.activity.DailyStepsRepository
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TodaysWorkout
import com.katarem.yourvitality.domain.workout.TodaysWorkoutResolver
import com.katarem.yourvitality.domain.workout.WeekProgress
import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import com.katarem.yourvitality.domain.workout.WorkoutStreak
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock

/**
 * Shows today's workout of the active plan with the workout streak and this week's training days, today's steps
 * against the daily goal while step counting is on, and today's calorie balance (with the measured activity while
 * step counting is active), where "today" is the date in the user's current time zone. Everything is recomputed
 * whenever its data change and whenever the screen is resumed ([onScreenResumed]), so reopening the app on another
 * day or in another time zone shows that day. A midnight passing while Home stays visible is not picked up; marking
 * the workout as done then still records the day Home shows. Each card reads its own sources, hence the many
 * collaborators.
 */
@Suppress("LongParameterList")
class HomeViewModel(
    private val repository: WorkoutPlanRepository,
    private val completionRepository: WorkoutCompletionRepository,
    private val mealLogRepository: MealLogRepository,
    private val profileRepository: UserProfileRepository,
    private val stepTracking: StepTracking,
    private val stepsRepository: DailyStepsRepository,
    private val activityReader: DailyActivityReader,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    // Only emits when the date actually changes, so resuming on the same day does not recompute anything.
    private val today = MutableStateFlow(currentDate())

    // Bumped on resume after a read failure, so the card reads again instead of staying in error.
    private val workoutRetries = MutableStateFlow(0)
    private val caloriesRetries = MutableStateFlow(0)
    private val stepsRetries = MutableStateFlow(0)

    init {
        observeTodaysWorkout()
        observeTodaysSteps()
        observeTodaysCalories()
    }

    /** Called each time Home becomes visible again (tab re-entry, app back from background). */
    fun onScreenResumed() {
        today.value = currentDate()
        if (state.value.storageError) workoutRetries.update { it + 1 }
        if (state.value.caloriesStorageError) caloriesRetries.update { it + 1 }
        if (state.value.stepsStorageError) stepsRetries.update { it + 1 }
        // The permission may have been allowed or revoked in the system settings meanwhile.
        stepTracking.refreshPermission()
        // The error belongs to a tap made before leaving Home; it is not shown again on return.
        mutableState.update { it.copy(completionSaveError = false) }
    }

    /** Records today's workout as completed. */
    fun onMarkWorkoutDone() = saveCompletion { date -> completionRepository.markCompleted(date) }

    /** Takes back today's completion. */
    fun onUndoWorkoutDone() = saveCompletion { date -> completionRepository.unmarkCompleted(date) }

    // The completions flow updates the card, so only the save outcome is handled here. A write failure is surfaced
    // through completionSaveError; the app has no logger to report it to.
    @Suppress("SwallowedException")
    private fun saveCompletion(save: suspend (LocalDate) -> Unit) {
        val date = today.value
        viewModelScope.launch {
            val saved =
                try {
                    save(date)
                    true
                } catch (error: IOException) {
                    false
                }
            mutableState.update { it.copy(completionSaveError = !saved) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTodaysWorkout() {
        viewModelScope.launch {
            workoutRetries
                .flatMapLatest {
                    // Caught per read, so a retry reads again after a failure.
                    combine(repository.plans, completionRepository.completedDates, today) { plans, completed, date ->
                        WorkoutOverview(
                            todaysWorkout =
                                TodaysWorkoutResolver
                                    .resolve(plans, date)
                                    .toUi(isCompleted = date in completed),
                            progress = plans.progressOn(date, completed),
                        )
                    }.map<WorkoutOverview, WorkoutOverview?> { it }
                        .catch { error ->
                            if (error !is IOException) throw error
                            emit(null)
                        }
                }.collect { overview ->
                    mutableState.update {
                        it.copy(
                            isLoading = false,
                            todaysWorkout = overview?.todaysWorkout,
                            progress = overview?.progress,
                            storageError = overview == null,
                        )
                    }
                }
        }
    }

    private class WorkoutOverview(
        val todaysWorkout: TodaysWorkoutUi,
        val progress: WorkoutProgressUi?,
    )

    // A plan without training days cannot be saved through the editor, so it counts as no active plan, as on the card.
    private fun WorkoutPlans.progressOn(
        date: LocalDate,
        completedDates: Set<LocalDate>,
    ): WorkoutProgressUi? {
        val trainingWeekdays =
            activePlan
                ?.days
                ?.map { it.dayOfWeek }
                ?.toSet()
                .orEmpty()
        if (trainingWeekdays.isEmpty()) return null
        return WorkoutProgressUi(
            streakDays = WorkoutStreak.of(trainingWeekdays, completedDates, date),
            thisWeek = WeekProgress.of(trainingWeekdays, completedDates, date).toImmutableList(),
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTodaysCalories() {
        viewModelScope.launch {
            combine(today, caloriesRetries) { date, _ -> date }
                .flatMapLatest { date ->
                    // Caught per read, so a later date change or retry reads again after a failure.
                    combine(
                        mealLogRepository.entriesOn(date),
                        profileRepository.profile,
                        activityReader.activityOn(date),
                    ) { entries, profile, activity ->
                        TodaysCaloriesUi(
                            date = date,
                            summary = DailyCalorieSummary.of(entries, profile, date, activity),
                        )
                    }.map<TodaysCaloriesUi, TodaysCaloriesUi?> { it }
                        .catch { error ->
                            if (error !is IOException) throw error
                            emit(null)
                        }
                }.collect { todaysCalories ->
                    mutableState.update {
                        it.copy(todaysCalories = todaysCalories, caloriesStorageError = todaysCalories == null)
                    }
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTodaysSteps() {
        viewModelScope.launch {
            combine(today, stepsRetries) { date, _ -> date }
                .flatMapLatest { date ->
                    // Caught per read, so a later date change or retry reads again after a failure.
                    stepTracking.status
                        .flatMapLatest { status ->
                            when {
                                !status.settings.enabled -> {
                                    flowOf(StepsLoad.Loaded(null))
                                }

                                !status.isActive -> {
                                    flowOf(StepsLoad.Loaded(TodaysStepsUi.Blocked))
                                }

                                else -> {
                                    stepsRepository.stepsOn(date).map { steps ->
                                        StepsLoad.Loaded(
                                            TodaysStepsUi.Counting(steps = steps, goal = status.settings.dailyGoal),
                                        )
                                    }
                                }
                            }
                        }.catch<StepsLoad> { error ->
                            if (error !is IOException) throw error
                            emit(StepsLoad.Failed)
                        }
                }.collect { load ->
                    mutableState.update {
                        when (load) {
                            is StepsLoad.Loaded -> it.copy(todaysSteps = load.steps, stepsStorageError = false)
                            StepsLoad.Failed -> it.copy(todaysSteps = null, stepsStorageError = true)
                        }
                    }
                }
        }
    }

    private sealed interface StepsLoad {
        data class Loaded(
            val steps: TodaysStepsUi?,
        ) : StepsLoad

        data object Failed : StepsLoad
    }

    private fun currentDate(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date

    private fun TodaysWorkout.toUi(isCompleted: Boolean): TodaysWorkoutUi =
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
                    isCompleted = isCompleted,
                )
            }
        }
}
