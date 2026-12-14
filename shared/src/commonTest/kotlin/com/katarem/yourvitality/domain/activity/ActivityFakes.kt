package com.katarem.yourvitality.domain.activity

import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.platform.ActivityRecognitionPermission
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import okio.IOException
import kotlin.time.Clock
import kotlin.time.Instant

/** In-memory settings; set [failOnRead] or [failOnSave] to make the next calls throw a storage error. */
class FakeStepTrackingSettingsRepository(
    initial: StepTrackingSettings = StepTrackingSettings.DEFAULT,
) : StepTrackingSettingsRepository {
    val stored = MutableStateFlow(initial)
    var failOnRead = false
    var failOnSave = false

    override val settings: Flow<StepTrackingSettings> =
        flow {
            if (failOnRead) throw IOException("read failed")
            stored.collect { emit(it) }
        }

    override suspend fun save(settings: StepTrackingSettings) {
        if (failOnSave) throw IOException("save failed")
        stored.value = settings
    }
}

/** In-memory daily steps with the same accounting as the Room repository; [failOnRead] breaks [stepsOn]. */
class FakeDailyStepsRepository(
    initialSteps: Map<LocalDate, Int> = emptyMap(),
) : DailyStepsRepository {
    val steps = MutableStateFlow(initialSteps)
    var lastReading: StepCounterReading? = null
    var failOnRead = false
    var failOnRecord = false

    override fun stepsOn(date: LocalDate): Flow<Int> =
        flow {
            if (failOnRead) throw IOException("read failed")
            steps.collect { emit(it[date] ?: 0) }
        }

    override suspend fun record(
        reading: StepCounterReading,
        date: LocalDate,
    ) {
        if (failOnRecord) throw IOException("record failed")
        val added = reading.stepsSince(lastReading).toInt()
        steps.value = steps.value + (date to (steps.value[date] ?: 0) + added)
        lastReading = reading
    }

    override suspend fun clearLastReading() {
        lastReading = null
    }
}

/**
 * A step counter driven by the test: while collected, [readings] repeats [current] (if any) and then every value
 * sent with [emit]. [listeners] counts the active collectors.
 */
class FakeStepSensor(
    override var isAvailable: Boolean = true,
    var current: StepCounterReading? = null,
) : StepSensor {
    private val updates = MutableSharedFlow<StepCounterReading>(extraBufferCapacity = 16)
    var listeners = 0
        private set

    suspend fun emit(reading: StepCounterReading) {
        current = reading
        updates.emit(reading)
    }

    override fun readings(): Flow<StepCounterReading> =
        if (!isAvailable) {
            emptyFlow()
        } else {
            flow {
                listeners++
                try {
                    current?.let { emit(it) }
                    updates.collect { emit(it) }
                } finally {
                    listeners--
                }
            }
        }
}

class FakeActivityRecognitionPermission(
    var granted: Boolean = true,
) : ActivityRecognitionPermission {
    var settingsOpened = 0
        private set

    override fun isGranted(): Boolean = granted

    override fun openSettings() {
        settingsOpened++
    }
}

/** Records the pending alarm: `null` when there is none. */
class FakeStepReadingAlarmScheduler : StepReadingAlarmScheduler {
    var scheduledAt: Instant? = null
        private set

    override fun scheduleAt(instant: Instant) {
        scheduledAt = instant
    }

    override fun cancel() {
        scheduledAt = null
    }
}

class MutableTestClock(
    var now: Instant,
) : Clock {
    override fun now(): Instant = now
}

/** A [StepTracking] and [DailyActivityReader] wired to fakes; step counting is off unless [settings] turns it on. */
class StepTrackingFixture(
    settings: StepTrackingSettings = StepTrackingSettings.DEFAULT,
    val clock: MutableTestClock = MutableTestClock(Instant.parse("2027-01-04T09:00:00Z")),
    val timeZone: TimeZone = TimeZone.of("Europe/Madrid"),
    val settingsRepository: FakeStepTrackingSettingsRepository = FakeStepTrackingSettingsRepository(settings),
    val stepsRepository: FakeDailyStepsRepository = FakeDailyStepsRepository(),
    val sensor: FakeStepSensor = FakeStepSensor(),
    val permission: FakeActivityRecognitionPermission = FakeActivityRecognitionPermission(),
    val scheduler: FakeStepReadingAlarmScheduler = FakeStepReadingAlarmScheduler(),
) {
    val stepTracking =
        StepTracking(
            settingsRepository = settingsRepository,
            stepsRepository = stepsRepository,
            sensor = sensor,
            permission = permission,
            scheduler = scheduler,
            clock = clock,
            timeZoneProvider = TimeZoneProvider { timeZone },
        )

    fun activityReader(
        planRepository: WorkoutPlanRepository,
        completionRepository: WorkoutCompletionRepository,
    ) = DailyActivityReader(
        stepTracking = stepTracking,
        stepsRepository = stepsRepository,
        planRepository = planRepository,
        completionRepository = completionRepository,
    )

    /** Whether tracking is active as the app would see it, for tests that only need the flag. */
    val activeChanges: Flow<Boolean> = stepTracking.status.map { it.isActive }
}
