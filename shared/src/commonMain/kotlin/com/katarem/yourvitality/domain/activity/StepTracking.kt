package com.katarem.yourvitality.domain.activity

import com.katarem.yourvitality.domain.reminder.NextReminderTime
import com.katarem.yourvitality.platform.ActivityRecognitionPermission
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * Counts the user's daily steps with the phone's step counter. The counter only gives the steps since the device
 * booted, so steps are recorded as the difference between readings and credited to the day of the later reading.
 * Readings are taken while the app is in the foreground ([recordWhileActive]) and by a daily alarm shortly before
 * midnight ([recordScheduledReading]), so most steps land on the day they were taken. Steps between the last reading
 * and a reboot are lost, because the counter starts again from zero.
 *
 * Settings changes and readings go through one lock, so a reading never mixes with turning counting off and on.
 * Storage failures propagate as `okio.IOException`. Its collaborators are the settings, the steps store, the
 * platform's sensor, permission and alarm, and the clock.
 */
@Suppress("LongParameterList")
class StepTracking(
    private val settingsRepository: StepTrackingSettingsRepository,
    private val stepsRepository: DailyStepsRepository,
    private val sensor: StepSensor,
    private val permission: ActivityRecognitionPermission,
    private val scheduler: StepReadingAlarmScheduler,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    private val lock = Mutex()

    // The permission can change in the system settings without the app being told, so it is read again on demand.
    private val permissionChecks = MutableStateFlow(0)

    /** The settings with what the phone allows; the permission is read again on every [refreshPermission]. */
    val status: Flow<StepTrackingStatus> =
        combine(settingsRepository.settings, permissionChecks) { settings, _ ->
            StepTrackingStatus(
                settings = settings,
                sensorAvailable = sensor.isAvailable,
                permissionGranted = permission.isGranted(),
            )
        }.distinctUntilChanged()

    /** Reads the permission again, e.g. when the app comes back from the system settings. */
    fun refreshPermission() {
        permissionChecks.update { it + 1 }
    }

    /**
     * Saves [settings] and schedules or cancels the daily reading. Turning counting on starts from a new baseline, so
     * the steps taken while it was off are not counted.
     */
    suspend fun update(settings: StepTrackingSettings) =
        lock.withLock {
            val wasEnabled = settingsRepository.settings.first().enabled
            if (settings.enabled && !wasEnabled) stepsRepository.clearLastReading()
            settingsRepository.save(settings)
            schedule(settings)
        }

    /** Re-creates the daily reading alarm from the saved settings, e.g. at app start. */
    suspend fun syncSchedule() =
        lock.withLock {
            schedule(settingsRepository.settings.first())
        }

    /**
     * Records every reading of the step counter while tracking is active, until cancelled. A reading that cannot be
     * stored is reported to [onStorageError] and the next one is still recorded.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun recordWhileActive(onStorageError: (IOException) -> Unit) {
        status
            .map { it.isActive }
            .distinctUntilChanged()
            .flatMapLatest { active -> if (active) sensor.readings() else emptyFlow() }
            .collect { reading ->
                try {
                    record(reading)
                } catch (error: IOException) {
                    onStorageError(error)
                }
            }
    }

    /**
     * Takes one reading if tracking is active, then schedules the next daily reading. Called by the daily alarm and
     * after events that drop alarms (reboot, clock or time zone change, app update).
     */
    suspend fun recordScheduledReading() {
        val status = status.first()
        try {
            if (status.isActive) {
                withTimeoutOrNull(SENSOR_TIMEOUT) { sensor.readings().firstOrNull() }?.let { record(it) }
            }
        } finally {
            // The alarm is one-shot: whatever happened, the next reading must stay scheduled.
            lock.withLock { schedule(settingsRepository.settings.first()) }
        }
    }

    private suspend fun record(reading: StepCounterReading) =
        lock.withLock {
            stepsRepository.record(reading, today())
        }

    private fun schedule(settings: StepTrackingSettings) {
        if (settings.enabled) {
            scheduler.scheduleAt(NextReminderTime.after(clock.now(), timeZoneProvider.current(), DAILY_READING_TIME))
        } else {
            scheduler.cancel()
        }
    }

    private fun today(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date

    companion object {
        /** Late enough to catch the day's steps, early enough that a few minutes' delay still lands before midnight. */
        val DAILY_READING_TIME = LocalTime(hour = 23, minute = 50)

        /** The step counter normally answers at once; some phones only report on the next step. */
        private val SENSOR_TIMEOUT = 5.seconds
    }
}
