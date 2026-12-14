package com.katarem.yourvitality.domain.activity

import kotlin.time.Instant

/** Keeps at most one pending alarm that reads the step counter; scheduling a new one replaces the previous one. */
interface StepReadingAlarmScheduler {
    fun scheduleAt(instant: Instant)

    fun cancel()
}
