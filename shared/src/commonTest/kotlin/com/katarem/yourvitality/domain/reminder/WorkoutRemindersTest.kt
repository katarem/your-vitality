package com.katarem.yourvitality.domain.reminder

import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import com.katarem.yourvitality.platform.TimeZoneProvider
import com.katarem.yourvitality.ui.workout.FakeWorkoutPlanRepository
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class WorkoutRemindersTest {
    private val squat = Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0))
    private val pushUp = Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight)
    private val lunge = Exercise("Lunge", sets = 3, reps = 12, load = ExerciseLoad.Weighted(12.5))

    /** Trains on Monday (3 exercises) and Thursday. */
    private val fullBody =
        WorkoutPlan(
            id = 1,
            name = "Full body",
            days =
                listOf(
                    TrainingDay(DayOfWeek.MONDAY, listOf(squat, pushUp, lunge)),
                    TrainingDay(DayOfWeek.THURSDAY, listOf(pushUp)),
                ),
        )

    /** Trains on Tuesday (1 exercise). */
    private val legs = WorkoutPlan(id = 2, name = "Legs", days = listOf(TrainingDay(DayOfWeek.TUESDAY, listOf(lunge))))

    private val enabledAt18 = WorkoutReminderSettings(enabled = true, time = LocalTime(18, 0))
    private val monday = LocalDate(2027, 1, 4)

    private val settingsRepository = FakeWorkoutReminderSettingsRepository()
    private val planRepository = FakeWorkoutPlanRepository(WorkoutPlans(listOf(fullBody, legs), activePlanId = 1))
    private val scheduler = FakeReminderAlarmScheduler()
    private val notifier = FakeReminderNotifier()

    /** Monday 2027-01-04 10:00 in Madrid. */
    private val clock = MutableClock(Instant.parse("2027-01-04T09:00:00Z"))
    private var timeZone = TimeZone.of("Europe/Madrid")

    private val reminders =
        WorkoutReminders(
            settingsRepository = settingsRepository,
            planRepository = planRepository,
            scheduler = scheduler,
            notifier = notifier,
            clock = clock,
            timeZoneProvider = TimeZoneProvider { timeZone },
        )

    @Test
    fun enablingSavesTheSettingsAndSchedulesTheNextReminder() =
        runTest {
            reminders.update(enabledAt18)

            assertEquals(enabledAt18, settingsRepository.stored.value)
            assertEquals(Instant.parse("2027-01-04T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun changingTheTimeReplacesTheAlarm() =
        runTest {
            reminders.update(enabledAt18)

            reminders.update(enabledAt18.copy(time = LocalTime(7, 0)))

            assertEquals(Instant.parse("2027-01-05T06:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun disablingCancelsTheAlarm() =
        runTest {
            reminders.update(enabledAt18)

            reminders.update(enabledAt18.copy(enabled = false))

            assertNull(scheduler.scheduledAt)
        }

    @Test
    fun syncScheduleRecreatesTheAlarmFromTheSavedSettings() =
        runTest {
            settingsRepository.stored.value = enabledAt18

            reminders.syncSchedule()

            assertEquals(Instant.parse("2027-01-04T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun syncScheduleUsesTheCurrentTimeZone() =
        runTest {
            settingsRepository.stored.value = enabledAt18
            timeZone = TimeZone.of("America/New_York")

            reminders.syncSchedule()

            assertEquals(Instant.parse("2027-01-04T23:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun syncScheduleWithRemindersOffLeavesNoAlarm() =
        runTest {
            scheduler.scheduledAt = Instant.parse("2027-01-04T17:00:00Z")

            reminders.syncSchedule()

            assertNull(scheduler.scheduledAt)
        }

    @Test
    fun aDueReminderOnATrainingDayNamesThePlanAndTodaysExerciseCount() =
        runTest {
            reminders.update(enabledAt18)
            clock.now = Instant.parse("2027-01-04T17:00:00Z")

            reminders.deliverDueReminder()

            assertEquals(listOf(WorkoutReminder(planName = "Full body", exerciseCount = 3)), notifier.shown)
            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun noReminderOnARestDayButTheNextOneIsScheduled() =
        runTest {
            reminders.update(enabledAt18)
            clock.now = Instant.parse("2027-01-05T17:00:00Z")

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
            assertEquals(Instant.parse("2027-01-06T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun noReminderWithoutAPlan() =
        runTest {
            planRepository.stored.value = WorkoutPlans(plans = emptyList(), activePlanId = null)
            reminders.update(enabledAt18)
            clock.now = Instant.parse("2027-01-04T17:00:00Z")

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun noReminderWhenRemindersAreOff() =
        runTest {
            clock.now = Instant.parse("2027-01-04T17:00:00Z")

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
            assertNull(scheduler.scheduledAt)
        }

    @Test
    fun aPlanReadFailureShowsNothingAndStillSchedulesTheNextReminder() =
        runTest {
            reminders.update(enabledAt18)
            planRepository.failOnRead = true
            clock.now = Instant.parse("2027-01-04T17:00:00Z")

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun aFailureRecordingTheDayStillSchedulesTheNextReminder() =
        runTest {
            reminders.update(enabledAt18)
            settingsRepository.failOnLastHandled = true
            clock.now = Instant.parse("2027-01-04T17:00:00Z")

            assertFailsWith<okio.IOException> { reminders.deliverDueReminder() }

            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun aFailureShowingTheReminderStillSchedulesTheNextOne() =
        runTest {
            reminders.update(enabledAt18)
            notifier.failure = IllegalStateException("notification failed")
            clock.now = Instant.parse("2027-01-04T17:00:00Z")

            assertFailsWith<IllegalStateException> { reminders.deliverDueReminder() }

            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun aSettingsReadFailurePropagates() =
        runTest {
            settingsRepository.failOnRead = true

            assertFailsWith<okio.IOException> { reminders.deliverDueReminder() }
        }

    @Test
    fun aChangeOfActivePlanIsUsedByTheNextReminder() =
        runTest {
            reminders.update(enabledAt18)
            planRepository.setActive(legs.id)
            clock.now = Instant.parse("2027-01-05T17:00:00Z")

            reminders.deliverDueReminder()

            assertEquals(listOf(WorkoutReminder(planName = "Legs", exerciseCount = 1)), notifier.shown)
        }

    @Test
    fun aMissedReminderIsDeliveredLaterTheSameDay() =
        runTest {
            reminders.update(enabledAt18)
            // The device was off at 18:00 and boots at 23:30.
            clock.now = Instant.parse("2027-01-04T22:30:00Z")

            reminders.deliverDueReminder()

            assertEquals(listOf(WorkoutReminder(planName = "Full body", exerciseCount = 3)), notifier.shown)
            assertEquals(monday, settingsRepository.lastHandled)
            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun aReminderIsDeliveredOnlyOncePerDay() =
        runTest {
            reminders.update(enabledAt18)
            clock.now = Instant.parse("2027-01-04T17:00:00Z")
            reminders.deliverDueReminder()

            // A reboot or time zone change later that day.
            clock.now = Instant.parse("2027-01-04T19:00:00Z")
            reminders.deliverDueReminder()

            assertEquals(1, notifier.shown.size)
        }

    @Test
    fun nothingIsDeliveredBeforeTheReminderTime() =
        runTest {
            reminders.update(enabledAt18)
            clock.now = Instant.parse("2027-01-04T16:59:00Z")

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
            assertNull(settingsRepository.lastHandled)
            assertEquals(Instant.parse("2027-01-04T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun aMissedReminderFromAnEarlierDayIsNotDelivered() =
        runTest {
            reminders.update(enabledAt18)
            // Off all Monday evening; boots on Tuesday morning, a rest day before its reminder time.
            clock.now = Instant.parse("2027-01-05T07:00:00Z")

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
        }

    @Test
    fun enablingAfterTodaysTimeDeliversNothingForToday() =
        runTest {
            clock.now = Instant.parse("2027-01-04T19:00:00Z")
            reminders.update(enabledAt18)

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
            assertEquals(Instant.parse("2027-01-05T17:00:00Z"), scheduler.scheduledAt)
        }

    @Test
    fun movingTheTimeEarlierThanNowDeliversNothingForToday() =
        runTest {
            reminders.update(enabledAt18)
            clock.now = Instant.parse("2027-01-04T15:00:00Z")
            reminders.update(enabledAt18.copy(time = LocalTime(12, 0)))

            reminders.deliverDueReminder()

            assertTrue(notifier.shown.isEmpty())
        }
}
