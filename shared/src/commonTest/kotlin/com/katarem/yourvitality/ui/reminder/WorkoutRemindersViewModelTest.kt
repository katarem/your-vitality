package com.katarem.yourvitality.ui.reminder

import com.katarem.yourvitality.domain.reminder.FakeReminderAlarmScheduler
import com.katarem.yourvitality.domain.reminder.FakeReminderNotifier
import com.katarem.yourvitality.domain.reminder.FakeWorkoutReminderSettingsRepository
import com.katarem.yourvitality.domain.reminder.MutableClock
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettings
import com.katarem.yourvitality.domain.reminder.WorkoutReminders
import com.katarem.yourvitality.platform.NotificationPermission
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.ui.workout.FakeWorkoutPlanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutRemindersViewModelTest {
    private val settingsRepository = FakeWorkoutReminderSettingsRepository()
    private val scheduler = FakeReminderAlarmScheduler()
    private val permission = FakeNotificationPermission()

    private val reminders =
        WorkoutReminders(
            settingsRepository = settingsRepository,
            planRepository = FakeWorkoutPlanRepository(),
            scheduler = scheduler,
            notifier = FakeReminderNotifier(),
            // Monday 2027-01-04 10:00 in Madrid.
            clock = MutableClock(Instant.parse("2027-01-04T09:00:00Z")),
            timeZoneProvider = TimeZoneProvider { TimeZone.of("Europe/Madrid") },
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun remindersStartOffAt1800() =
        runTest {
            val viewModel = createViewModel()
            assertTrue(viewModel.state.value.isLoading)

            advanceUntilIdle()

            assertEquals(
                WorkoutRemindersUiState(isLoading = false, enabled = false, time = LocalTime(18, 0)),
                viewModel.state.value,
            )
        }

    @Test
    fun enablingWithPermissionTurnsRemindersOnWithoutAsking() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.enabled)
            assertFalse(viewModel.state.value.requestPermission)
            assertTrue(settingsRepository.stored.value.enabled)
            assertEquals(Instant.parse("2027-01-04T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun enablingWithoutPermissionAsksForItFirst() =
        runTest {
            permission.granted = false
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.requestPermission)
            assertFalse(viewModel.state.value.enabled)
            assertFalse(settingsRepository.stored.value.enabled)

            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestLaunched)
            assertFalse(viewModel.state.value.requestPermission)
        }

    @Test
    fun grantingThePermissionTurnsRemindersOn() =
        runTest {
            permission.granted = false
            val viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestLaunched)

            permission.granted = true
            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestFinished)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.enabled)
            assertFalse(viewModel.state.value.showNotificationsBlocked)
            assertEquals(Instant.parse("2027-01-04T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun denyingThePermissionKeepsRemindersOffAndShowsTheHint() =
        runTest {
            permission.granted = false
            val viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestLaunched)

            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestFinished)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.enabled)
            assertTrue(viewModel.state.value.showNotificationsBlocked)
            assertFalse(settingsRepository.stored.value.enabled)
            assertNull(scheduler.scheduledAt)
        }

    @Test
    fun theHintGoesAwayWhenNotificationsAreAllowedInTheSettings() =
        runTest {
            permission.granted = false
            val viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestFinished)
            viewModel.onEvent(WorkoutRemindersEvent.OpenNotificationSettings)
            assertEquals(1, permission.settingsOpened)

            permission.granted = true
            viewModel.onEvent(WorkoutRemindersEvent.ScreenResumed)

            assertFalse(viewModel.state.value.showNotificationsBlocked)
        }

    @Test
    fun remindersOnWithNotificationsBlockedLaterShowTheHint() =
        runTest {
            settingsRepository.stored.value = WorkoutReminderSettings(enabled = true, time = LocalTime(18, 0))
            val viewModel = createViewModel()
            advanceUntilIdle()
            assertFalse(viewModel.state.value.showNotificationsBlocked)

            permission.granted = false
            viewModel.onEvent(WorkoutRemindersEvent.ScreenResumed)

            assertTrue(viewModel.state.value.enabled)
            assertTrue(viewModel.state.value.showNotificationsBlocked)
        }

    @Test
    fun disablingTurnsRemindersOffAndCancelsTheAlarm() =
        runTest {
            settingsRepository.stored.value = WorkoutReminderSettings(enabled = true, time = LocalTime(18, 0))
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(false))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.enabled)
            assertNull(scheduler.scheduledAt)
        }

    @Test
    fun pickingATimeSavesItAndClosesThePicker() =
        runTest {
            settingsRepository.stored.value = WorkoutReminderSettings(enabled = true, time = LocalTime(18, 0))
            val viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onEvent(WorkoutRemindersEvent.TimeClicked)
            assertTrue(viewModel.state.value.isTimePickerOpen)

            viewModel.onEvent(WorkoutRemindersEvent.TimePicked(LocalTime(7, 15)))
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isTimePickerOpen)
            assertEquals(LocalTime(7, 15), viewModel.state.value.time)
            assertEquals(LocalTime(7, 15), settingsRepository.stored.value.time)
            assertEquals(Instant.parse("2027-01-05T06:15:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun dismissingThePickerKeepsTheTime() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onEvent(WorkoutRemindersEvent.TimeClicked)

            viewModel.onEvent(WorkoutRemindersEvent.TimePickerDismissed)

            assertFalse(viewModel.state.value.isTimePickerOpen)
            assertEquals(LocalTime(18, 0), viewModel.state.value.time)
        }

    @Test
    fun aTimePickedRightAfterTurningRemindersOnKeepsThemOn() =
        runTest {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            viewModel.onEvent(WorkoutRemindersEvent.TimePicked(LocalTime(7, 15)))
            advanceUntilIdle()

            assertEquals(
                WorkoutReminderSettings(enabled = true, time = LocalTime(7, 15)),
                settingsRepository.stored.value,
            )
        }

    @Test
    fun theBlockedHintStaysWhenTheTimeIsChangedAfterADenial() =
        runTest {
            permission.granted = false
            val viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            viewModel.onEvent(WorkoutRemindersEvent.PermissionRequestFinished)

            viewModel.onEvent(WorkoutRemindersEvent.TimePicked(LocalTime(7, 15)))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.showNotificationsBlocked)
            assertFalse(viewModel.state.value.enabled)
        }

    @Test
    fun aSaveFailureIsShown() =
        runTest {
            settingsRepository.failOnSave = true
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onEvent(WorkoutRemindersEvent.EnabledChanged(true))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.showStorageError)
            // Back to what is stored.
            assertFalse(viewModel.state.value.enabled)
        }

    @Test
    fun aReadFailureIsShown() =
        runTest {
            settingsRepository.failOnRead = true
            val viewModel = createViewModel()
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isLoading)
            assertTrue(viewModel.state.value.showStorageError)
        }

    private fun createViewModel() = WorkoutRemindersViewModel(reminders = reminders, permission = permission)

    private class FakeNotificationPermission : NotificationPermission {
        var granted = true
        var settingsOpened = 0

        override fun isGranted(): Boolean = granted

        override fun openSettings() {
            settingsOpened++
        }
    }
}
