package com.katarem.yourvitality.ui.meal.log

import com.katarem.yourvitality.domain.activity.FakeDailyStepsRepository
import com.katarem.yourvitality.domain.activity.StepTrackingFixture
import com.katarem.yourvitality.domain.activity.StepTrackingSettings
import com.katarem.yourvitality.domain.food.FakeFoodRecognizer
import com.katarem.yourvitality.domain.food.FakeFoodSearchProvider
import com.katarem.yourvitality.domain.food.pro.FakeProFoodModel
import com.katarem.yourvitality.domain.meal.DailyCalorieSummary
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.ui.meal.FakeMealLogRepository
import com.katarem.yourvitality.ui.meal.FakeUserProfileRepository
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorEvent
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorTarget
import com.katarem.yourvitality.ui.meal.editor.MealEntryEditorViewModel
import com.katarem.yourvitality.ui.workout.FakeWorkoutCompletionRepository
import com.katarem.yourvitality.ui.workout.FakeWorkoutPlanRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MealLogViewModelTest {
    private val sunday = LocalDate(2027, 1, 3)
    private val monday = LocalDate(2027, 1, 4)
    private val tuesday = LocalDate(2027, 1, 5)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsLoadingOnToday() =
        runTest {
            val viewModel = createViewModel(FakeMealLogRepository())

            assertEquals(MealLogUiState(date = monday, isToday = true, isLoading = true), viewModel.state.value)
        }

    @Test
    fun groupsEntriesByMealTypeInFixedOrder() =
        runTest {
            val repository =
                FakeMealLogRepository(
                    listOf(
                        entry(1, MealType.SNACK, "Apple", 80, "09:00"),
                        entry(2, MealType.LUNCH, "Yogurt", 120, "13:30"),
                        entry(3, MealType.BREAKFAST, "Toast", 200, "08:00"),
                        // Logged earlier than the yogurt, so it comes first although its id is higher.
                        entry(4, MealType.LUNCH, "Paella", 650, "13:00"),
                        entry(5, MealType.LUNCH, "Other day", 999, "13:00", date = sunday),
                    ),
                )
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals(
                persistentListOf(
                    MealGroupUi(MealType.BREAKFAST, persistentListOf(MealEntryUi(3, "Toast", 200)), 200),
                    MealGroupUi(
                        MealType.LUNCH,
                        persistentListOf(MealEntryUi(4, "Paella", 650), MealEntryUi(2, "Yogurt", 120)),
                        770,
                    ),
                    MealGroupUi(MealType.DINNER, persistentListOf(), 0),
                    MealGroupUi(MealType.SNACK, persistentListOf(MealEntryUi(1, "Apple", 80)), 80),
                ),
                state.groups,
            )
            assertEquals(1050, state.summary?.consumedKcal)
            assertFalse(state.isLoading)
        }

    @Test
    fun emptyDayStillShowsTheFourGroups() =
        runTest {
            val viewModel = createViewModel(FakeMealLogRepository())
            advanceUntilIdle()

            assertEquals(
                MealType.entries,
                viewModel.state.value.groups
                    .map { it.mealType },
            )
            assertTrue(
                viewModel.state.value.groups
                    .all { it.entries.isEmpty() && it.subtotalKcal == 0 },
            )
        }

    @Test
    fun summaryComparesWithTheProfileTarget() =
        runTest {
            val repository = FakeMealLogRepository(listOf(entry(1, MealType.LUNCH, "Paella", 650, "13:00")))
            val viewModel =
                createViewModel(repository, FakeUserProfileRepository(FakeUserProfileRepository.referenceProfile))
            advanceUntilIdle()

            assertEquals(DailyCalorieSummary(650, 1542, 892), viewModel.state.value.summary)
        }

    @Test
    fun whileStepsAreCountedEachDaysTargetAddsThatDaysSteps() =
        runTest {
            val steps =
                StepTrackingFixture(
                    settings = StepTrackingSettings(enabled = true, dailyGoal = 8_000),
                    stepsRepository =
                        FakeDailyStepsRepository(
                            mapOf(LocalDate(2027, 1, 4) to 10_000, LocalDate(2027, 1, 3) to 5_000),
                        ),
                )
            val viewModel =
                createViewModel(
                    FakeMealLogRepository(),
                    FakeUserProfileRepository(FakeUserProfileRepository.referenceProfile),
                    steps = steps,
                )
            advanceUntilIdle()

            // Sedentary 1542 + 10000 steps (204 kcal).
            assertEquals(
                1746,
                viewModel.state.value.summary
                    ?.targetKcal,
            )

            viewModel.onPreviousDay()
            advanceUntilIdle()

            // Sunday, 36 years old: sedentary 1548 + 5000 steps (102 kcal).
            assertEquals(
                DailyCalorieSummary.ActivityBreakdown(baseKcal = 1548, activityKcal = 102, steps = 5_000),
                viewModel.state.value.summary
                    ?.activityBreakdown,
            )
        }

    @Test
    fun withoutProfileTheSummaryHasNoTarget() =
        runTest {
            val repository = FakeMealLogRepository(listOf(entry(1, MealType.LUNCH, "Paella", 650, "13:00")))
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            assertEquals(DailyCalorieSummary(650, null, null), viewModel.state.value.summary)
        }

    @Test
    fun followsNewEntries() =
        runTest {
            val repository = FakeMealLogRepository()
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            repository.add(entry(0, MealType.DINNER, "Soup", 300, "20:00"))
            advanceUntilIdle()

            assertEquals(
                300,
                viewModel.state.value.groups
                    .single { it.mealType == MealType.DINNER }
                    .subtotalKcal,
            )
        }

    @Test
    fun todayFollowsTheUserTimeZone() =
        runTest {
            // 23:30 on Monday in UTC is already 00:30 on Tuesday in Madrid.
            val lateMonday = Instant.parse("2027-01-04T23:30:00Z")
            val repository =
                FakeMealLogRepository(
                    listOf(
                        entry(1, MealType.LUNCH, "Monday lunch", 500, "13:00"),
                        entry(2, MealType.BREAKFAST, "Tuesday breakfast", 300, "08:00", date = tuesday),
                    ),
                )
            val madrid = createViewModel(repository, now = lateMonday, timeZone = TimeZone.of("Europe/Madrid"))
            val utc = createViewModel(repository, now = lateMonday, timeZone = TimeZone.UTC)
            advanceUntilIdle()

            assertEquals(tuesday, madrid.state.value.date)
            assertEquals(
                300,
                madrid.state.value.summary
                    ?.consumedKcal,
            )
            assertEquals(monday, utc.state.value.date)
            assertEquals(
                500,
                utc.state.value.summary
                    ?.consumedKcal,
            )
        }

    @Test
    fun entrySavedForTodayLateAtNightIsStoredForTheDateInTheUserTimeZone() =
        runTest {
            // 23:30 on Monday in UTC is already 00:30 on Tuesday in Madrid.
            val repository = FakeMealLogRepository(now = Instant.parse("2027-01-04T23:30:00Z"))
            val dayView =
                createViewModel(
                    repository,
                    now = Instant.parse("2027-01-04T23:30:00Z"),
                    timeZone = TimeZone.of("Europe/Madrid"),
                )
            advanceUntilIdle()
            val editor =
                MealEntryEditorViewModel(
                    target = MealEntryEditorTarget.New(date = dayView.state.value.date),
                    repository = repository,
                    foodRecognizer = FakeFoodRecognizer(),
                    proFoodRecognizer = FakeFoodRecognizer(),
                    proFoodModel = FakeProFoodModel(),
                    foodSearchProvider = FakeFoodSearchProvider(),
                )

            editor.onEvent(MealEntryEditorEvent.NameChanged("Late snack"))
            editor.onEvent(MealEntryEditorEvent.KcalChanged("250"))
            editor.onEvent(MealEntryEditorEvent.MealTypeSelected(MealType.SNACK))
            editor.onEvent(MealEntryEditorEvent.Save)
            advanceUntilIdle()

            assertTrue(editor.state.value.isSaved)
            assertEquals(listOf(tuesday), repository.stored.value.map { it.date })
            assertEquals(tuesday, dayView.state.value.date)
            assertEquals(
                250,
                dayView.state.value.summary
                    ?.consumedKcal,
            )
        }

    @Test
    fun previousAndNextDayMoveTheViewButNeverPastToday() =
        runTest {
            val repository =
                FakeMealLogRepository(
                    listOf(
                        entry(1, MealType.LUNCH, "Paella", 650, "13:00"),
                        entry(2, MealType.BREAKFAST, "Toast", 200, "08:00", date = sunday),
                    ),
                )
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            viewModel.onNextDay()
            advanceUntilIdle()
            assertEquals(monday, viewModel.state.value.date)
            assertTrue(viewModel.state.value.isToday)

            viewModel.onPreviousDay()
            advanceUntilIdle()
            assertEquals(sunday, viewModel.state.value.date)
            assertFalse(viewModel.state.value.isToday)
            assertEquals(
                200,
                viewModel.state.value.summary
                    ?.consumedKcal,
            )
            assertEquals(
                listOf("Toast"),
                viewModel.state.value.groups.flatMap { group ->
                    group.entries.map { it.name }
                },
            )

            viewModel.onNextDay()
            advanceUntilIdle()
            assertEquals(monday, viewModel.state.value.date)
            assertTrue(viewModel.state.value.isToday)
            assertEquals(
                650,
                viewModel.state.value.summary
                    ?.consumedKcal,
            )
        }

    @Test
    fun resumingOnANewDayFollowsTodayOnlyWhenTodayWasShown() =
        runTest {
            // Monday 21:00 in Madrid.
            val clock = MutableClock(Instant.parse("2027-01-04T20:00:00Z"))
            val showingToday = createViewModel(FakeMealLogRepository(), clock = clock)
            val showingSunday = createViewModel(FakeMealLogRepository(), clock = clock)
            showingSunday.onPreviousDay()
            advanceUntilIdle()

            // Tuesday 08:00 in Madrid.
            clock.now = Instant.parse("2027-01-05T07:00:00Z")
            showingToday.onScreenResumed()
            showingSunday.onScreenResumed()
            advanceUntilIdle()

            assertEquals(tuesday, showingToday.state.value.date)
            assertTrue(showingToday.state.value.isToday)
            assertEquals(sunday, showingSunday.state.value.date)
            assertFalse(showingSunday.state.value.isToday)
            // Monday is no longer today, so the user can now move forward to it and then to Tuesday.
            showingSunday.onNextDay()
            showingSunday.onNextDay()
            showingSunday.onNextDay()
            advanceUntilIdle()
            assertEquals(tuesday, showingSunday.state.value.date)
        }

    @Test
    fun readFailureShowsStorageError() =
        runTest {
            val repository = FakeMealLogRepository().apply { failOnRead = true }
            val viewModel = createViewModel(repository)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertFalse(state.isLoading)
            assertNull(state.summary)

            // Moving to another day reads again.
            repository.failOnRead = false
            viewModel.onPreviousDay()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.storageError)
            assertEquals(4, viewModel.state.value.groups.size)
        }

    private fun entry(
        id: Long,
        mealType: MealType,
        name: String,
        kcal: Int,
        time: String,
        date: LocalDate = monday,
    ) = MealEntry(
        id = id,
        date = date,
        mealType = mealType,
        name = name,
        kcal = kcal,
        loggedAt = Instant.parse("${date}T$time:00Z"),
    )

    private fun createViewModel(
        repository: FakeMealLogRepository,
        profileRepository: FakeUserProfileRepository = FakeUserProfileRepository(),
        // Monday 2027-01-04 10:00 in Madrid.
        now: Instant = Instant.parse("2027-01-04T09:00:00Z"),
        timeZone: TimeZone = TimeZone.of("Europe/Madrid"),
        clock: Clock = MutableClock(now),
        steps: StepTrackingFixture = StepTrackingFixture(),
        planRepository: FakeWorkoutPlanRepository = FakeWorkoutPlanRepository(),
        completionRepository: FakeWorkoutCompletionRepository = FakeWorkoutCompletionRepository(),
    ) = MealLogViewModel(
        repository = repository,
        profileRepository = profileRepository,
        activityReader = steps.activityReader(planRepository, completionRepository),
        clock = clock,
        timeZoneProvider = TimeZoneProvider { timeZone },
    )

    private class MutableClock(
        var now: Instant,
    ) : Clock {
        override fun now(): Instant = now
    }
}
