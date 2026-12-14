package com.katarem.yourvitality.domain.reminder

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

object NextReminderTime {
    /**
     * The first instant strictly after [now] at which the wall clock in [timeZone] reads [time]: today if that is
     * still ahead, otherwise tomorrow. A time skipped by a daylight saving change resolves to the instant just after
     * the gap.
     */
    fun after(
        now: Instant,
        timeZone: TimeZone,
        time: LocalTime,
    ): Instant {
        val today = now.toLocalDateTime(timeZone).date
        val todaysReminder = reminderOn(today, timeZone, time)
        return if (todaysReminder >
            now
        ) {
            todaysReminder
        } else {
            reminderOn(today.plus(DatePeriod(days = 1)), timeZone, time)
        }
    }

    /** The instant at which the reminder of [day] is due. */
    fun reminderOn(
        day: LocalDate,
        timeZone: TimeZone,
        time: LocalTime,
    ): Instant = LocalDateTime(day, time).toInstant(timeZone)
}
