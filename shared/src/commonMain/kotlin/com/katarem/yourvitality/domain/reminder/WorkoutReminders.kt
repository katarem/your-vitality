package com.katarem.yourvitality.domain.reminder

import com.katarem.yourvitality.domain.workout.TodaysWorkout
import com.katarem.yourvitality.domain.workout.TodaysWorkoutResolver
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import okio.IOException
import kotlin.time.Clock

/**
 * Workout reminders: one alarm a day at the chosen time; when it is due, a reminder is shown if the active plan
 * trains today. Whether to remind is decided when the reminder is due, so changes to the plans never need the alarm
 * to be rescheduled. At most one reminder is handled per local day, which lets a reminder missed while the device
 * was off be delivered later that day without ever repeating it.
 *
 * Every change to the alarm goes through one lock, so concurrent triggers (settings change, app start, alarm,
 * reboot) cannot leave a stale alarm behind. Storage failures propagate as [IOException].
 */
class WorkoutReminders(
    private val settingsRepository: WorkoutReminderSettingsRepository,
    private val planRepository: WorkoutPlanRepository,
    private val scheduler: ReminderAlarmScheduler,
    private val notifier: ReminderNotifier,
    private val clock: Clock,
    private val timeZoneProvider: TimeZoneProvider,
) {
    private val lock = Mutex()

    val settings: Flow<WorkoutReminderSettings> = settingsRepository.settings

    /**
     * Saves [settings] and reschedules. If today's reminder time has already passed, today counts as handled: the
     * user was not asking for a reminder at that time, so none is delivered late.
     */
    suspend fun update(settings: WorkoutReminderSettings) =
        lock.withLock {
            settingsRepository.save(settings)
            if (settings.enabled && isDueToday(settings)) settingsRepository.saveLastHandledDay(today())
            schedule(settings)
        }

    /** Re-creates the alarm from the saved settings, e.g. at app start. */
    suspend fun syncSchedule() =
        lock.withLock {
            schedule(settingsRepository.settings.first())
        }

    /**
     * Delivers today's reminder if it is due and was not handled yet, then schedules the next one. Called when the
     * alarm fires and after events that drop or skip alarms (reboot, clock or time zone change, app update).
     */
    suspend fun deliverDueReminder() =
        lock.withLock {
            val settings = settingsRepository.settings.first()
            try {
                if (settings.enabled && isDueToday(settings)) remindForToday()
            } finally {
                // The alarm is one-shot: whatever happened today, the next reminder must stay scheduled.
                schedule(settings)
            }
        }

    @Suppress("SwallowedException")
    private suspend fun remindForToday() {
        val today = today()
        if (settingsRepository.lastHandledDay() == today) return
        val plans =
            try {
                planRepository.plans.first()
            } catch (error: IOException) {
                // Nothing to remind about without the plan; the next day's reminder is still scheduled.
                return
            }
        settingsRepository.saveLastHandledDay(today)
        val workout = TodaysWorkoutResolver.resolve(plans, today)
        if (workout is TodaysWorkout.Training) {
            notifier.show(WorkoutReminder(planName = workout.planName, exerciseCount = workout.day.exercises.size))
        }
    }

    private fun schedule(settings: WorkoutReminderSettings) {
        if (settings.enabled) {
            scheduler.scheduleAt(NextReminderTime.after(clock.now(), timeZoneProvider.current(), settings.time))
        } else {
            scheduler.cancel()
        }
    }

    private fun isDueToday(settings: WorkoutReminderSettings): Boolean =
        NextReminderTime.reminderOn(today(), timeZoneProvider.current(), settings.time) <= clock.now()

    private fun today(): LocalDate = clock.now().toLocalDateTime(timeZoneProvider.current()).date
}
