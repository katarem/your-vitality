package com.katarem.yourvitality.domain.activity

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class StepTrackingTest {
    private val monday = LocalDate(2027, 1, 4)
    private val tuesday = LocalDate(2027, 1, 5)
    private val on = StepTrackingSettings(enabled = true, dailyGoal = 8_000)

    @Test
    fun turningCountingOnSchedulesTheDailyReadingAt2350AndTurningItOffCancelsIt() =
        runTest {
            val fixture = StepTrackingFixture()

            fixture.stepTracking.update(on)

            // 23:50 in Madrid is 22:50 UTC in winter.
            assertEquals(Instant.parse("2027-01-04T22:50:00Z"), fixture.scheduler.scheduledAt)
            assertEquals(on, fixture.settingsRepository.stored.value)

            fixture.stepTracking.update(on.copy(enabled = false))

            assertNull(fixture.scheduler.scheduledAt)
        }

    @Test
    fun whileActiveEveryReadingAddsTheStepsSinceThePreviousOneToToday() =
        runTest {
            val fixture = StepTrackingFixture(settings = on, sensor = FakeStepSensor(current = reading(10_000)))
            backgroundScope.launch { fixture.stepTracking.recordWhileActive(onStorageError = {}) }
            runCurrent()

            fixture.sensor.emit(reading(10_400))
            runCurrent()
            fixture.sensor.emit(reading(11_000))
            runCurrent()

            // The first value is only the baseline: the steps before it are not known to be today's.
            assertEquals(mapOf(monday to 1_000), fixture.stepsRepository.steps.value)
        }

    @Test
    fun stepsTakenWhileCountingWasOffAreNotCounted() =
        runTest {
            val fixture = StepTrackingFixture(sensor = FakeStepSensor(current = reading(1_000)))
            backgroundScope.launch { fixture.stepTracking.recordWhileActive(onStorageError = {}) }
            fixture.stepTracking.update(on)
            runCurrent()
            fixture.sensor.emit(reading(1_500))
            runCurrent()

            fixture.stepTracking.update(on.copy(enabled = false))
            runCurrent()
            assertEquals(0, fixture.sensor.listeners)
            fixture.sensor.current = reading(5_000)
            fixture.stepTracking.update(on)
            runCurrent()
            fixture.sensor.emit(reading(5_200))
            runCurrent()

            assertEquals(mapOf(monday to 700), fixture.stepsRepository.steps.value)
        }

    @Test
    fun withoutThePermissionTheSensorIsNotReadAndTrackingIsNotActive() =
        runTest {
            val fixture =
                StepTrackingFixture(
                    settings = on,
                    permission = FakeActivityRecognitionPermission(granted = false),
                    sensor = FakeStepSensor(current = reading(1_000)),
                )
            backgroundScope.launch { fixture.stepTracking.recordWhileActive(onStorageError = {}) }
            runCurrent()

            assertEquals(0, fixture.sensor.listeners)
            assertFalse(
                fixture.stepTracking.status
                    .first()
                    .isActive,
            )

            fixture.permission.granted = true
            fixture.stepTracking.refreshPermission()
            runCurrent()

            assertEquals(1, fixture.sensor.listeners)
            assertTrue(
                fixture.stepTracking.status
                    .first()
                    .isActive,
            )
        }

    @Test
    fun withoutAStepCounterTrackingIsNeverActive() =
        runTest {
            val fixture = StepTrackingFixture(settings = on, sensor = FakeStepSensor(isAvailable = false))

            val status = fixture.stepTracking.status.first()

            assertFalse(status.sensorAvailable)
            assertFalse(status.isActive)
        }

    @Test
    fun theScheduledReadingCreditsTheDayItIsTakenOnAndSchedulesTheNextOne() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)
            fixture.stepsRepository.lastReading = reading(2_000)
            // Monday 23:50 in Madrid.
            fixture.clock.now = Instant.parse("2027-01-04T22:50:00Z")
            fixture.sensor.current = reading(9_000)

            fixture.stepTracking.recordScheduledReading()

            assertEquals(mapOf(monday to 7_000), fixture.stepsRepository.steps.value)
            assertEquals(Instant.parse("2027-01-05T22:50:00Z"), fixture.scheduler.scheduledAt)

            // Tuesday 08:00: the steps since the last reading belong to Tuesday.
            fixture.clock.now = Instant.parse("2027-01-05T07:00:00Z")
            fixture.sensor.current = reading(9_300)
            fixture.stepTracking.recordScheduledReading()

            assertEquals(mapOf(monday to 7_000, tuesday to 300), fixture.stepsRepository.steps.value)
        }

    @Test
    fun afterARebootTheScheduledReadingCreditsTheStepsSinceTheBoot() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)
            fixture.stepsRepository.lastReading = StepCounterReading(counter = 20_000, bootCount = 5)
            fixture.sensor.current = StepCounterReading(counter = 250, bootCount = 6)

            fixture.stepTracking.recordScheduledReading()

            assertEquals(mapOf(monday to 250), fixture.stepsRepository.steps.value)
        }

    @Test
    fun aScheduledReadingWhileInactiveRecordsNothingButKeepsTheAlarm() =
        runTest {
            val fixture =
                StepTrackingFixture(
                    settings = on,
                    permission = FakeActivityRecognitionPermission(granted = false),
                    sensor = FakeStepSensor(current = reading(9_000)),
                )

            fixture.stepsRepository.lastReading = reading(1_000)

            fixture.stepTracking.recordScheduledReading()

            // The steps taken while blocked must not be credited when counting resumes, so the baseline is dropped.
            assertEquals(emptyMap(), fixture.stepsRepository.steps.value)
            assertNull(fixture.stepsRepository.lastReading)
            assertEquals(Instant.parse("2027-01-04T22:50:00Z"), fixture.scheduler.scheduledAt)
        }

    @Test
    fun aReadingThatCannotBeStoredIsReportedAndTheNextOneIsStillRecorded() =
        runTest {
            val fixture = StepTrackingFixture(settings = on, sensor = FakeStepSensor(current = reading(1_000)))
            var errors = 0
            fixture.stepsRepository.failOnRecord = true
            backgroundScope.launch { fixture.stepTracking.recordWhileActive(onStorageError = { errors++ }) }
            runCurrent()

            fixture.stepsRepository.failOnRecord = false
            fixture.sensor.emit(reading(1_100))
            runCurrent()
            fixture.sensor.emit(reading(1_300))
            runCurrent()

            assertEquals(1, errors)
            assertEquals(mapOf(monday to 200), fixture.stepsRepository.steps.value)
        }

    @Test
    fun stepsTakenWhileThePermissionWasRevokedAreNotCreditedWhenItIsGrantedAgain() =
        runTest {
            val fixture = StepTrackingFixture(settings = on, sensor = FakeStepSensor(current = reading(1_000)))
            backgroundScope.launch { fixture.stepTracking.recordWhileActive(onStorageError = {}) }
            runCurrent()
            fixture.sensor.emit(reading(1_500))
            runCurrent()

            fixture.permission.granted = false
            fixture.stepTracking.refreshPermission()
            runCurrent()
            fixture.sensor.current = reading(9_000)
            fixture.permission.granted = true
            fixture.stepTracking.refreshPermission()
            runCurrent()
            fixture.sensor.emit(reading(9_100))
            runCurrent()

            assertEquals(mapOf(monday to 600), fixture.stepsRepository.steps.value)
        }

    @Test
    fun aDailyAlarmArrivingAfterMidnightCreditsTheDayItWasDueOn() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)
            fixture.stepsRepository.lastReading = reading(2_000)
            fixture.sensor.current = reading(9_000)
            // Due Monday 23:50 in Madrid, delivered Tuesday 00:40.
            fixture.clock.now = Instant.parse("2027-01-04T23:40:00Z")

            fixture.stepTracking.recordScheduledReading(dueAt = Instant.parse("2027-01-04T22:50:00Z"))

            assertEquals(mapOf(monday to 7_000), fixture.stepsRepository.steps.value)
            assertEquals(Instant.parse("2027-01-05T22:50:00Z"), fixture.scheduler.scheduledAt)
        }

    @Test
    fun aDueTimeAheadOfTheClockCreditsToday() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)
            fixture.stepsRepository.lastReading = reading(2_000)
            fixture.sensor.current = reading(2_500)

            // The clock was moved back after the alarm was set: the due day has not started yet.
            fixture.stepTracking.recordScheduledReading(dueAt = Instant.parse("2027-01-05T22:50:00Z"))

            assertEquals(mapOf(monday to 500), fixture.stepsRepository.steps.value)
        }

    @Test
    fun settingsThatCannotBeReadAreReportedInsteadOfFailingTheRecording() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)
            fixture.settingsRepository.failOnRead = true
            var errors = 0

            fixture.stepTracking.recordWhileActive(onStorageError = { errors++ })

            assertEquals(1, errors)
        }

    @Test
    fun syncScheduleRecreatesTheAlarmFromTheSavedSettings() =
        runTest {
            val fixture = StepTrackingFixture(settings = on)

            fixture.stepTracking.syncSchedule()

            assertEquals(Instant.parse("2027-01-04T22:50:00Z"), fixture.scheduler.scheduledAt)
        }

    private fun reading(counter: Long) = StepCounterReading(counter = counter, bootCount = 1)
}
