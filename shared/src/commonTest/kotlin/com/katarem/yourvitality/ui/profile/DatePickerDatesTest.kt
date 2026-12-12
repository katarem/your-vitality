package com.katarem.yourvitality.ui.profile

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DatePickerDatesTest {
    @Test
    fun utcMidnightIsThatCalendarDay() {
        assertEquals(LocalDate(1996, 6, 15), DatePickerDates.toLocalDate(millisAt("1996-06-15T00:00:00Z")))
    }

    @Test
    fun lastMillisecondBeforeUtcMidnightIsStillThatCalendarDay() {
        assertEquals(LocalDate(1996, 6, 15), DatePickerDates.toLocalDate(millisAt("1996-06-15T23:59:59.999Z")))
    }

    @Test
    fun oneMillisecondBeforeUtcMidnightIsThePreviousDay() {
        assertEquals(LocalDate(1996, 6, 14), DatePickerDates.toLocalDate(millisAt("1996-06-14T23:59:59.999Z")))
    }

    @Test
    fun leapDayRoundTrips() {
        val leapDay = LocalDate(2000, 2, 29)

        assertEquals(millisAt("2000-02-29T00:00:00Z"), DatePickerDates.toUtcEpochMillis(leapDay))
        assertEquals(leapDay, DatePickerDates.toLocalDate(DatePickerDates.toUtcEpochMillis(leapDay)))
    }

    @Test
    fun datesBeforeTheEpochAreSupported() {
        assertEquals(LocalDate(1926, 1, 5), DatePickerDates.toLocalDate(millisAt("1926-01-05T00:00:00Z")))
    }

    private fun millisAt(isoInstant: String): Long = Instant.parse(isoInstant).toEpochMilliseconds()
}
