package com.katarem.yourvitality.domain.reminder

import kotlin.time.Instant

/** Keeps at most one pending reminder alarm; scheduling a new one replaces the previous one. */
interface ReminderAlarmScheduler {
    fun scheduleAt(instant: Instant)

    fun cancel()
}
