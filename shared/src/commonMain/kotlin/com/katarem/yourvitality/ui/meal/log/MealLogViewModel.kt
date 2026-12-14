package com.katarem.yourvitality.ui.meal.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.katarem.yourvitality.domain.activity.DailyActivity
import com.katarem.yourvitality.domain.activity.DailyActivityReader
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealLogRepository
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.collections.immutable.ImmutableList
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
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock

/**
 * The meal log of one day, starting at today in the user's current time zone. The user can move to previous days
 * and back, never past today. On resume ([onScreenResumed]) a view that was showing today follows the new today.
 * While step counting is active, each day's target includes that day's measured activity.
 */
class MealLogViewModel(
    private val repository: MealLogRepository,
    private val profileRepository: UserProfileRepository,
    private val activityReader: DailyActivityReader,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) : ViewModel() {
    private val selection = MutableStateFlow(currentDate().let { DaySelection(date = it, today = it) })

    private val mutableState = MutableStateFlow(MealLogUiState(date = selection.value.date))
    val state: StateFlow<MealLogUiState> = mutableState.asStateFlow()

    init {
        observeSelectedDay()
    }

    fun onPreviousDay() {
        selection.update { it.copy(date = it.date.minus(1, DateTimeUnit.DAY)) }
    }

    /** No-op on today: future days cannot be logged. */
    fun onNextDay() {
        selection.update { if (it.date < it.today) it.copy(date = it.date.plus(1, DateTimeUnit.DAY)) else it }
    }

    /** Called each time the day view becomes visible again (tab re-entry, app back from background). */
    fun onScreenResumed() {
        val newToday = currentDate()
        selection.update { current ->
            val date = if (current.date == current.today || current.date > newToday) newToday else current.date
            DaySelection(date = date, today = newToday)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSelectedDay() {
        viewModelScope.launch {
            selection
                .flatMapLatest { day ->
                    // Caught per day, so moving to another day reads again after a failure.
                    combine(
                        repository.entriesOn(day.date),
                        profileRepository.profile,
                        activityReader.activityOn(day.date),
                    ) { entries, profile, activity ->
                        DayLoad.Loaded(day, entries, profile, activity)
                    }.catch<DayLoad> { error ->
                        if (error !is IOException) throw error
                        emit(DayLoad.Failed(day))
                    }
                }.collect { load -> mutableState.value = load.toUiState() }
        }
    }

    private fun currentDate(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date

    private data class DaySelection(
        val date: LocalDate,
        val today: LocalDate,
    )

    private sealed interface DayLoad {
        val day: DaySelection

        data class Loaded(
            override val day: DaySelection,
            val entries: List<MealEntry>,
            val profile: UserProfile?,
            val activity: DailyActivity?,
        ) : DayLoad

        data class Failed(
            override val day: DaySelection,
        ) : DayLoad
    }

    private fun DayLoad.toUiState(): MealLogUiState {
        val base = MealLogUiState(date = day.date, isToday = day.date == day.today, isLoading = false)
        return when (this) {
            is DayLoad.Loaded -> {
                base.copy(
                    groups = groupByMealType(entries),
                    summary = DailyCalorieSummary.of(entries, profile, day.date, activity),
                )
            }

            is DayLoad.Failed -> {
                base.copy(storageError = true)
            }
        }
    }

    private companion object {
        /** The four groups in [MealType] order; entries keep the logging order given by the repository. */
        fun groupByMealType(entries: List<MealEntry>): ImmutableList<MealGroupUi> =
            MealType.entries
                .map { mealType ->
                    val ofType = entries.filter { it.mealType == mealType }
                    MealGroupUi(
                        mealType = mealType,
                        entries =
                            ofType
                                .map {
                                    MealEntryUi(
                                        id = it.id,
                                        name = it.name,
                                        kcal = it.kcal,
                                    )
                                }.toImmutableList(),
                        subtotalKcal = ofType.sumOf { it.kcal },
                    )
                }.toImmutableList()
    }
}
