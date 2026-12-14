package com.katarem.yourvitality.domain.reminder

import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class NextReminderTimeTest {
    private val madrid = TimeZone.of("Europe/Madrid")

    /** Monday 2027-01-04 10:00 in Madrid (UTC+1). */
    private val mondayMorning = Instant.parse("2027-01-04T09:00:00Z")

    @Test
    fun aTimeLaterTodayIsToday() {
        assertEquals(
            Instant.parse("2027-01-04T17:00:00Z"),
            NextReminderTime.after(mondayMorning, madrid, LocalTime(18, 0)),
        )
    }

    @Test
    fun aTimeAlreadyPassedTodayIsTomorrow() {
        assertEquals(
            Instant.parse("2027-01-05T08:30:00Z"),
            NextReminderTime.after(mondayMorning, madrid, LocalTime(9, 30)),
        )
    }

    @Test
    fun theCurrentMinuteIsTomorrow() {
        assertEquals(
            Instant.parse("2027-01-05T09:00:00Z"),
            NextReminderTime.after(mondayMorning, madrid, LocalTime(10, 0)),
        )
    }

    @Test
    fun aTimeSkippedBySpringForwardIsRightAfterTheGap() {
        // On 2027-03-28 Madrid clocks jump from 02:00 to 03:00; 02:30 does not exist and resolves to 03:30 CEST.
        val saturdayNight = Instant.parse("2027-03-27T22:00:00Z")

        assertEquals(
            Instant.parse("2027-03-28T01:30:00Z"),
            NextReminderTime.after(saturdayNight, madrid, LocalTime(2, 30)),
        )
    }

    @Test
    fun aTimeRepeatedByFallBackIsItsFirstOccurrence() {
        // On 2027-10-31 Madrid clocks go back from 03:00 to 02:00; 02:30 happens twice, first in CEST (UTC+2).
        val saturdayNight = Instant.parse("2027-10-30T22:00:00Z")

        assertEquals(
            Instant.parse("2027-10-31T00:30:00Z"),
            NextReminderTime.after(saturdayNight, madrid, LocalTime(2, 30)),
        )
    }

    @Test
    fun theTimeIsReadInTheGivenTimeZone() {
        assertEquals(
            Instant.parse("2027-01-04T23:00:00Z"),
            NextReminderTime.after(mondayMorning, TimeZone.of("America/New_York"), LocalTime(18, 0)),
        )
    }
}
