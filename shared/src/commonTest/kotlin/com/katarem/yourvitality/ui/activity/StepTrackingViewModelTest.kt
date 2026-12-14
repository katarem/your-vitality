package com.katarem.yourvitality.ui.activity

import com.katarem.yourvitality.domain.activity.FakeActivityRecognitionPermission
import com.katarem.yourvitality.domain.activity.FakeStepSensor
import com.katarem.yourvitality.domain.activity.StepTrackingFixture
import com.katarem.yourvitality.domain.activity.StepTrackingSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StepTrackingViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun countingIsOffWithAGoalOf8000ByDefault() =
        runTest {
            val viewModel = createViewModel(StepTrackingFixture())
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isLoading)
            assertFalse(state.enabled)
            assertTrue(state.sensorAvailable)
            assertEquals(8_000, state.savedGoal)
            assertEquals("8000", state.goalInput)
        }

    @Test
    fun turningCountingOnWithThePermissionSavesItAndSchedulesTheDailyReading() =
        runTest {
            val fixture = StepTrackingFixture()
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            viewModel.onEvent(StepTrackingEvent.EnabledChanged(true))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.enabled)
            assertTrue(fixture.settingsRepository.stored.value.enabled)
            assertNotNull(fixture.scheduler.scheduledAt)
            assertFalse(viewModel.state.value.requestPermission)
        }

    @Test
    fun withoutThePermissionTurningOnAsksForItAndAGrantTurnsCountingOn() =
        runTest {
            val fixture = StepTrackingFixture(permission = FakeActivityRecognitionPermission(granted = false))
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            viewModel.onEvent(StepTrackingEvent.EnabledChanged(true))
            assertTrue(viewModel.state.value.requestPermission)
            viewModel.onEvent(StepTrackingEvent.PermissionRequestLaunched)
            assertFalse(viewModel.state.value.requestPermission)
            assertFalse(fixture.settingsRepository.stored.value.enabled)

            fixture.permission.granted = true
            viewModel.onEvent(StepTrackingEvent.PermissionRequestFinished)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.enabled)
            assertTrue(fixture.settingsRepository.stored.value.enabled)
            assertFalse(viewModel.state.value.showPermissionDenied)
        }

    @Test
    fun aDeniedPermissionKeepsCountingOffAndOffersTheSettings() =
        runTest {
            val fixture = StepTrackingFixture(permission = FakeActivityRecognitionPermission(granted = false))
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            viewModel.onEvent(StepTrackingEvent.EnabledChanged(true))
            viewModel.onEvent(StepTrackingEvent.PermissionRequestLaunched)
            viewModel.onEvent(StepTrackingEvent.PermissionRequestFinished)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.enabled)
            assertFalse(fixture.settingsRepository.stored.value.enabled)
            assertTrue(viewModel.state.value.showPermissionDenied)

            viewModel.onEvent(StepTrackingEvent.OpenPermissionSettings)
            assertEquals(1, fixture.permission.settingsOpened)

            // Back from the settings with the permission allowed: the hint goes away.
            fixture.permission.granted = true
            viewModel.onEvent(StepTrackingEvent.ScreenResumed)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showPermissionDenied)
        }

    @Test
    fun aPermissionRevokedWhileCountingIsOnShowsTheHint() =
        runTest {
            val fixture = StepTrackingFixture(settings = StepTrackingSettings(enabled = true, dailyGoal = 8_000))
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showPermissionDenied)

            fixture.permission.granted = false
            viewModel.onEvent(StepTrackingEvent.ScreenResumed)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.enabled)
            assertTrue(viewModel.state.value.showPermissionDenied)
        }

    @Test
    fun withoutAStepCounterTheCardSaysSo() =
        runTest {
            val viewModel = createViewModel(StepTrackingFixture(sensor = FakeStepSensor(isAvailable = false)))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.sensorAvailable)
        }

    @Test
    fun aValidGoalIsSaved() =
        runTest {
            val fixture = StepTrackingFixture()
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            viewModel.onEvent(StepTrackingEvent.GoalChanged(" 10000 "))
            viewModel.onEvent(StepTrackingEvent.SaveGoal)
            advanceUntilIdle()

            assertEquals(10_000, fixture.settingsRepository.stored.value.dailyGoal)
            assertEquals(10_000, viewModel.state.value.savedGoal)
            assertEquals("10000", viewModel.state.value.goalInput)
            assertTrue(viewModel.state.value.goalSaved)
            assertNull(viewModel.state.value.goalError)
        }

    @Test
    fun theGoalLimitsAreAccepted() =
        runTest {
            val fixture = StepTrackingFixture()
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            listOf(1_000, 50_000).forEach { goal ->
                viewModel.onEvent(StepTrackingEvent.GoalChanged(goal.toString()))
                viewModel.onEvent(StepTrackingEvent.SaveGoal)
                advanceUntilIdle()

                assertNull(viewModel.state.value.goalError)
                assertEquals(goal, fixture.settingsRepository.stored.value.dailyGoal)
            }
        }

    @Test
    fun anInvalidGoalShowsAnErrorAndIsNotSaved() =
        runTest {
            val fixture = StepTrackingFixture()
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            listOf(
                "abc" to StepGoalError.INVALID_WHOLE_NUMBER,
                "8000.5" to StepGoalError.INVALID_WHOLE_NUMBER,
                "999" to StepGoalError.OUT_OF_RANGE,
                "50001" to StepGoalError.OUT_OF_RANGE,
            ).forEach { (input, error) ->
                viewModel.onEvent(StepTrackingEvent.GoalChanged(input))
                viewModel.onEvent(StepTrackingEvent.SaveGoal)
                advanceUntilIdle()

                assertEquals(error, viewModel.state.value.goalError, input)
                assertFalse(viewModel.state.value.goalSaved)
            }
            assertEquals(8_000, fixture.settingsRepository.stored.value.dailyGoal)

            // Editing clears the error.
            viewModel.onEvent(StepTrackingEvent.GoalChanged("1000"))
            assertNull(viewModel.state.value.goalError)
        }

    @Test
    fun aSaveThatFailsRestoresThePreviousSettingsAndShowsTheError() =
        runTest {
            val fixture = StepTrackingFixture()
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()
            fixture.settingsRepository.failOnSave = true

            viewModel.onEvent(StepTrackingEvent.EnabledChanged(true))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.enabled)
            assertTrue(viewModel.state.value.showStorageError)
        }

    @Test
    fun settingsThatCannotBeReadShowTheError() =
        runTest {
            val fixture = StepTrackingFixture()
            fixture.settingsRepository.failOnRead = true
            val viewModel = createViewModel(fixture)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isLoading)
            assertTrue(viewModel.state.value.showStorageError)
        }

    private fun createViewModel(fixture: StepTrackingFixture) =
        StepTrackingViewModel(stepTracking = fixture.stepTracking, permission = fixture.permission)
}
