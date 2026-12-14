package com.katarem.yourvitality.ui.profile

import app.cash.turbine.test
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import okio.IOException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val repository = FakeUserProfileRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun validMaleProfileIsSavedAndShowsItsTarget() =
        runTest {
            val viewModel = createViewModel()

            viewModel.fillForm(validMaleForm)
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals(listOf(validMaleProfile), repository.savedProfiles)
            assertEquals(2759, viewModel.state.value.targetKcal)
            assertFalse(viewModel.state.value.floorApplied)
            assertFalse(viewModel.state.value.errors.hasErrors)
        }

    @Test
    fun whileActivityIsMeasuredTheTargetIsTheSedentaryBaseAndFollowsTheTrackingState() =
        runTest {
            val measured = MutableStateFlow(true)
            val viewModel = createViewModel(activityMeasuredChanges = measured)

            viewModel.fillForm(validMaleForm)
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            // BMR 1780 × 1.2 instead of × 1.55 (moderate).
            assertTrue(viewModel.state.value.activityMeasured)
            assertEquals(2136, viewModel.state.value.targetKcal)

            measured.value = false
            advanceUntilIdle()

            assertFalse(viewModel.state.value.activityMeasured)
            assertEquals(2759, viewModel.state.value.targetKcal)
        }

    @Test
    fun validFemaleProfileBelowFloorIsSavedWithFloorApplied() =
        runTest {
            val viewModel = createViewModel()

            viewModel.fillForm(validFemaleForm)
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    UserProfile(
                        birthDate = LocalDate(2001, 6, 15),
                        sex = Sex.FEMALE,
                        weightKg = 60.0,
                        heightCm = 165.0,
                        activityLevel = ActivityLevel.SEDENTARY,
                        goal = WeightGoal.LOSE,
                    ),
                ),
                repository.savedProfiles,
            )
            assertEquals(1345, viewModel.state.value.targetKcal)
            assertTrue(viewModel.state.value.floorApplied)
        }

    @Test
    fun savingEmitsSavingStateBeforeTheTarget() =
        runTest {
            val viewModel = createViewModel()
            viewModel.fillForm(validMaleForm)
            advanceUntilIdle()

            viewModel.state.test {
                assertNull(awaitItem().targetKcal)

                viewModel.onEvent(ProfileEvent.Save)

                assertTrue(awaitItem().isSaving)
                val saved = awaitItem()
                assertFalse(saved.isSaving)
                assertEquals(2759, saved.targetKcal)
            }
        }

    @Test
    fun ageUnder14IsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(birthDate = "2013-01-05"),
            expected = ProfileFormErrors(birthDate = ProfileFieldError.AGE_OUT_OF_RANGE),
        )

    @Test
    fun ageOver100IsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(birthDate = "1926-01-04"),
            expected = ProfileFormErrors(birthDate = ProfileFieldError.AGE_OUT_OF_RANGE),
        )

    @Test
    fun agesOf14And100AreAccepted() =
        runTest {
            listOf("2013-01-04", "1926-01-05").forEach { birthDate ->
                val viewModel = createViewModel()

                viewModel.fillForm(validMaleForm.copy(birthDate = birthDate))
                viewModel.onEvent(ProfileEvent.Save)
                advanceUntilIdle()

                assertNull(viewModel.state.value.errors.birthDate, "birth date $birthDate")
            }
            assertEquals(2, repository.savedProfiles.size)
        }

    @Test
    fun futureBirthDateIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(birthDate = "2027-01-05"),
            expected = ProfileFormErrors(birthDate = ProfileFieldError.FUTURE_DATE),
        )

    @Test
    fun malformedBirthDateIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(birthDate = "15/06/1996"),
            expected = ProfileFormErrors(birthDate = ProfileFieldError.INVALID_DATE),
        )

    @Test
    fun weightBelow30KgIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(weightKg = "29.9"),
            expected = ProfileFormErrors(weightKg = ProfileFieldError.WEIGHT_OUT_OF_RANGE),
        )

    @Test
    fun weightAbove300KgIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(weightKg = "300.1"),
            expected = ProfileFormErrors(weightKg = ProfileFieldError.WEIGHT_OUT_OF_RANGE),
        )

    @Test
    fun heightBelow100CmIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(heightCm = "99.9"),
            expected = ProfileFormErrors(heightCm = ProfileFieldError.HEIGHT_OUT_OF_RANGE),
        )

    @Test
    fun heightAbove250CmIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(heightCm = "250.1"),
            expected = ProfileFormErrors(heightCm = ProfileFieldError.HEIGHT_OUT_OF_RANGE),
        )

    @Test
    fun nonNumericWeightIsRejected() =
        assertOnlyFieldRejected(
            form = validMaleForm.copy(weightKg = "eighty"),
            expected = ProfileFormErrors(weightKg = ProfileFieldError.INVALID_NUMBER),
        )

    @Test
    fun emptyFormMarksEveryFieldAsRequired() =
        assertOnlyFieldRejected(
            form = ProfileForm(),
            expected =
                ProfileFormErrors(
                    birthDate = ProfileFieldError.REQUIRED,
                    sex = ProfileFieldError.REQUIRED,
                    weightKg = ProfileFieldError.REQUIRED,
                    heightCm = ProfileFieldError.REQUIRED,
                    activityLevel = ProfileFieldError.REQUIRED,
                    goal = ProfileFieldError.REQUIRED,
                ),
        )

    @Test
    fun boundaryWeightAndHeightAreAccepted() =
        runTest {
            val viewModel = createViewModel()

            viewModel.fillForm(validMaleForm.copy(weightKg = "30", heightCm = "250"))
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.errors.hasErrors)
            assertEquals(1, repository.savedProfiles.size)
        }

    @Test
    fun commaIsAcceptedAsDecimalSeparator() =
        runTest {
            val viewModel = createViewModel()

            viewModel.fillForm(validMaleForm.copy(weightKg = "80,5"))
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertEquals(80.5, repository.savedProfiles.single().weightKg)
        }

    @Test
    fun editingAFieldClearsOnlyItsError() =
        runTest {
            val viewModel = createViewModel()
            viewModel.fillForm(validMaleForm.copy(weightKg = "20", heightCm = "90"))
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            viewModel.onEvent(ProfileEvent.WeightChanged("80"))

            assertNull(viewModel.state.value.errors.weightKg)
            assertEquals(ProfileFieldError.HEIGHT_OUT_OF_RANGE, viewModel.state.value.errors.heightCm)
        }

    @Test
    fun ageUsesTheDateInTheInjectedTimeZone() =
        runTest {
            // 23:30 UTC on 4 January is already 5 January in Madrid, the 14th birthday.
            val viewModel =
                createViewModel(now = Instant.parse("2027-01-04T23:30:00Z"), timeZone = TimeZone.of("Europe/Madrid"))

            viewModel.fillForm(validMaleForm.copy(birthDate = "2013-01-05"))
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertNull(viewModel.state.value.errors.birthDate)
            assertEquals(1, repository.savedProfiles.size)
        }

    @Test
    fun savedProfileFillsTheFormAndShowsItsTargetOnStart() =
        runTest {
            repository.stored.value = validMaleProfile

            val viewModel = createViewModel()
            advanceUntilIdle()

            val state = viewModel.state.value
            assertEquals("1996-06-15", state.birthDate)
            assertEquals(Sex.MALE, state.sex)
            assertEquals("80", state.weightKg)
            assertEquals("180", state.heightCm)
            assertEquals(ActivityLevel.MODERATE, state.activityLevel)
            assertEquals(WeightGoal.MAINTAIN, state.goal)
            assertEquals(2759, state.targetKcal)
        }

    @Test
    fun readFailureShowsStorageErrorAndKeepsTheFormUsable() =
        runTest {
            val viewModel = createViewModel(repository = FailingUserProfileRepository(failOnRead = true))
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertEquals(ProfileUiState(storageError = true), state)
        }

    @Test
    fun writeFailureShowsStorageErrorAndNoTarget() =
        runTest {
            val viewModel = createViewModel(repository = FailingUserProfileRepository(failOnSave = true))
            viewModel.fillForm(validMaleForm)

            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertTrue(state.storageError)
            assertFalse(state.isSaving)
            assertNull(state.targetKcal)
            assertEquals("1996-06-15", state.birthDate)
        }

    @Test
    fun successfulSaveAfterWriteFailureClearsTheStorageError() =
        runTest {
            val failingRepository = FailingUserProfileRepository(failOnSave = true)
            val viewModel = createViewModel(repository = failingRepository)
            viewModel.fillForm(validMaleForm)
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            failingRepository.failOnSave = false
            viewModel.onEvent(ProfileEvent.Save)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.storageError)
            assertEquals(2759, viewModel.state.value.targetKcal)
        }

    @Test
    fun nonIoReadFailureIsNotTurnedIntoAStorageError() {
        val failure = IllegalStateException("bug")
        assertFailsWith<IllegalStateException> {
            runTest {
                createViewModel(repository = FailingUserProfileRepository(failOnRead = true, readFailure = failure))
                advanceUntilIdle()
            }
        }
    }

    @Test
    fun pickedDateIsStoredAsTheUtcCalendarDayWhateverTheUserTimeZone() =
        runTest {
            // Material 3 reports a picked day as UTC midnight; a negative-offset zone must not shift it to the 14th.
            val viewModel = createViewModel(timeZone = TimeZone.of("America/Los_Angeles"))

            viewModel.onEvent(ProfileEvent.BirthDatePicked(Instant.parse("1996-06-15T00:00:00Z").toEpochMilliseconds()))

            assertEquals("1996-06-15", viewModel.state.value.birthDate)
        }

    @Test
    fun pickingADateClearsTheBirthDateErrorAndClosesThePicker() =
        runTest {
            val viewModel = createViewModel()
            viewModel.onEvent(ProfileEvent.Save)
            viewModel.onEvent(ProfileEvent.BirthDatePickerOpened)

            viewModel.onEvent(ProfileEvent.BirthDatePicked(Instant.parse("1996-06-15T00:00:00Z").toEpochMilliseconds()))

            assertNull(viewModel.state.value.errors.birthDate)
            assertNull(viewModel.state.value.birthDatePicker)
        }

    @Test
    fun pickerOpensOnTheTypedDateAndStopsAtTodayInTheUserTimeZone() =
        runTest {
            // 23:30 UTC on 4 January is already 5 January in Madrid.
            val viewModel = createViewModel(now = Instant.parse("2027-01-04T23:30:00Z"))
            viewModel.onEvent(ProfileEvent.BirthDateChanged("1996-06-15"))

            viewModel.onEvent(ProfileEvent.BirthDatePickerOpened)

            assertEquals(
                BirthDatePickerUiState(
                    initialSelectedDateMillis = Instant.parse("1996-06-15T00:00:00Z").toEpochMilliseconds(),
                    maxSelectableDateMillis = Instant.parse("2027-01-05T00:00:00Z").toEpochMilliseconds(),
                    maxSelectableYear = 2027,
                ),
                viewModel.state.value.birthDatePicker,
            )
        }

    @Test
    fun pickerOpensWithoutSelectionWhenTheTypedDateIsInvalidOrInTheFuture() =
        runTest {
            val viewModel = createViewModel()
            listOf("", "15/06/1996", "2027-01-05").forEach { typed ->
                viewModel.onEvent(ProfileEvent.BirthDateChanged(typed))

                viewModel.onEvent(ProfileEvent.BirthDatePickerOpened)

                assertNull(
                    viewModel.state.value.birthDatePicker
                        ?.initialSelectedDateMillis,
                    "typed '$typed'",
                )
                viewModel.onEvent(ProfileEvent.BirthDatePickerDismissed)
                assertNull(viewModel.state.value.birthDatePicker)
            }
        }

    private fun assertOnlyFieldRejected(
        form: ProfileForm,
        expected: ProfileFormErrors,
    ) = runTest {
        val viewModel = createViewModel()

        viewModel.fillForm(form)
        viewModel.onEvent(ProfileEvent.Save)
        advanceUntilIdle()

        assertEquals(expected, viewModel.state.value.errors)
        assertEquals(emptyList(), repository.savedProfiles)
        assertNull(viewModel.state.value.targetKcal)
    }

    private fun createViewModel(
        now: Instant = Instant.parse("2027-01-04T09:00:00Z"),
        timeZone: TimeZone = TimeZone.of("Europe/Madrid"),
        repository: UserProfileRepository = this.repository,
        activityMeasuredChanges: Flow<Boolean> = flowOf(false),
    ) = ProfileViewModel(
        repository = repository,
        clock = FixedClock(now),
        timeZoneProvider = TimeZoneProvider { timeZone },
        activityMeasuredChanges = activityMeasuredChanges,
    )

    private fun ProfileViewModel.fillForm(form: ProfileForm) {
        onEvent(ProfileEvent.BirthDateChanged(form.birthDate))
        form.sex?.let { onEvent(ProfileEvent.SexSelected(it)) }
        onEvent(ProfileEvent.WeightChanged(form.weightKg))
        onEvent(ProfileEvent.HeightChanged(form.heightCm))
        form.activityLevel?.let { onEvent(ProfileEvent.ActivityLevelSelected(it)) }
        form.goal?.let { onEvent(ProfileEvent.GoalSelected(it)) }
    }

    private data class ProfileForm(
        val birthDate: String = "",
        val sex: Sex? = null,
        val weightKg: String = "",
        val heightCm: String = "",
        val activityLevel: ActivityLevel? = null,
        val goal: WeightGoal? = null,
    )

    private class FakeUserProfileRepository : UserProfileRepository {
        val stored = MutableStateFlow<UserProfile?>(null)
        val savedProfiles = mutableListOf<UserProfile>()

        override val profile: Flow<UserProfile?> = stored

        override suspend fun save(profile: UserProfile) {
            savedProfiles += profile
            stored.value = profile
        }
    }

    private class FailingUserProfileRepository(
        private val failOnRead: Boolean = false,
        var failOnSave: Boolean = false,
        private val readFailure: Throwable = IOException("read failed"),
    ) : UserProfileRepository {
        override val profile: Flow<UserProfile?> =
            flow {
                if (failOnRead) throw readFailure
                emit(null)
            }

        override suspend fun save(profile: UserProfile) {
            if (failOnSave) throw IOException("write failed")
        }
    }

    private class FixedClock(
        private val now: Instant,
    ) : Clock {
        override fun now(): Instant = now
    }

    private companion object {
        val validMaleForm =
            ProfileForm(
                birthDate = "1996-06-15",
                sex = Sex.MALE,
                weightKg = "80",
                heightCm = "180",
                activityLevel = ActivityLevel.MODERATE,
                goal = WeightGoal.MAINTAIN,
            )

        val validFemaleForm =
            ProfileForm(
                birthDate = "2001-06-15",
                sex = Sex.FEMALE,
                weightKg = "60",
                heightCm = "165",
                activityLevel = ActivityLevel.SEDENTARY,
                goal = WeightGoal.LOSE,
            )

        val validMaleProfile =
            UserProfile(
                birthDate = LocalDate(1996, 6, 15),
                sex = Sex.MALE,
                weightKg = 80.0,
                heightCm = 180.0,
                activityLevel = ActivityLevel.MODERATE,
                goal = WeightGoal.MAINTAIN,
            )
    }
}
