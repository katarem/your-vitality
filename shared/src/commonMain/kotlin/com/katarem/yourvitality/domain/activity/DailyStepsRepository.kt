package com.katarem.yourvitality.domain.activity

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Steps counted on each local day. Storage failures are reported as `okio.IOException`. */
interface DailyStepsRepository {
    /** Steps counted on [date] (0 if none); emits again whenever they change. */
    fun stepsOn(date: LocalDate): Flow<Int>

    /**
     * Adds the steps taken since the last recorded reading ([StepCounterReading.stepsSince]) to [date] and remembers
     * [reading] as the new last one, atomically.
     */
    suspend fun record(
        reading: StepCounterReading,
        date: LocalDate,
    )

    /** Forgets the last reading, so the next one only sets a new baseline (e.g. when counting is turned on again). */
    suspend fun clearLastReading()
}
