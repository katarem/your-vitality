package com.katarem.yourvitality.domain.activity

/**
 * A value of the phone's step counter: [counter] is the number of steps since the device booted and [bootCount] tells
 * which boot it belongs to, so a reboot is recognised even when the new counter already passed the old one.
 */
data class StepCounterReading(
    val counter: Long,
    val bootCount: Int,
) {
    /**
     * Steps taken between [previous] and this reading. Without a previous reading there is no baseline yet, so nothing
     * is counted. After a reboot the counter started again from zero, so all of it is new: the steps between the
     * previous reading and the shutdown are lost.
     */
    fun stepsSince(previous: StepCounterReading?): Long =
        when {
            previous == null -> 0
            bootCount != previous.bootCount || counter < previous.counter -> counter
            else -> counter - previous.counter
        }
}
