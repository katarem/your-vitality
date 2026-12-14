package com.katarem.yourvitality.domain.reminder

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import okio.IOException
import kotlin.time.Clock
import kotlin.time.Instant

/** In-memory settings; set [failOnRead] or [failOnSave] to make the next calls throw a storage error. */
class FakeWorkoutReminderSettingsRepository(
    initial: WorkoutReminderSettings = WorkoutReminderSettings.DEFAULT,
) : WorkoutReminderSettingsRepository {
    val stored = MutableStateFlow(initial)
    var lastHandled: LocalDate? = null
    var failOnRead = false
    var failOnSave = false
    var failOnLastHandled = false

    override val settings: Flow<WorkoutReminderSettings> =
        flow {
            if (failOnRead) throw IOException("read failed")
            stored.collect { emit(it) }
        }

    override suspend fun save(settings: WorkoutReminderSettings) {
        if (failOnSave) throw IOException("save failed")
        stored.value = settings
    }

    override suspend fun lastHandledDay(): LocalDate? {
        if (failOnLastHandled) throw IOException("read failed")
        return lastHandled
    }

    override suspend fun saveLastHandledDay(day: LocalDate) {
        if (failOnLastHandled) throw IOException("save failed")
        lastHandled = day
    }
}

/** Records the pending alarm: `null` when there is none. */
class FakeReminderAlarmScheduler : ReminderAlarmScheduler {
    var scheduledAt: Instant? = null

    override fun scheduleAt(instant: Instant) {
        scheduledAt = instant
    }

    override fun cancel() {
        scheduledAt = null
    }
}

class FakeReminderNotifier : ReminderNotifier {
    val shown = mutableListOf<WorkoutReminder>()
    var failure: Exception? = null

    override suspend fun show(reminder: WorkoutReminder) {
        failure?.let { throw it }
        shown += reminder
    }
}

class MutableClock(
    var now: Instant,
) : Clock {
    override fun now(): Instant = now
}
