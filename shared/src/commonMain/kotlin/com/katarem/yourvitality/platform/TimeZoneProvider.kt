package com.katarem.yourvitality.platform

import kotlinx.datetime.TimeZone

/**
 * Supplies the time zone that defines "today" for the user.
 * A named type (instead of `() -> TimeZone`) so Koin does not key it by the erased `Function0`.
 */
fun interface TimeZoneProvider {
    fun current(): TimeZone
}
