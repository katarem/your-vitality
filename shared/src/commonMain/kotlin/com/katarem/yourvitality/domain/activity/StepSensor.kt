package com.katarem.yourvitality.domain.activity

import kotlinx.coroutines.flow.Flow

/** The phone's step counter. */
interface StepSensor {
    /** Whether the phone has a step counter at all. */
    val isAvailable: Boolean

    /**
     * The counter's values while collected: the current one as soon as the sensor reports it, then one per new step.
     * Completes without values when the sensor is missing or may not be read.
     */
    fun readings(): Flow<StepCounterReading>
}
