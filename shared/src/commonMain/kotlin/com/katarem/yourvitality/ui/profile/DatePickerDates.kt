package com.katarem.yourvitality.ui.profile

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Conversions for the Material 3 date picker, which represents a calendar day as UTC midnight epoch
 * milliseconds. They always use UTC: using the device zone would shift the day in negative-offset zones.
 */
internal object DatePickerDates {
    fun toLocalDate(utcEpochMillis: Long): LocalDate =
        Instant.fromEpochMilliseconds(utcEpochMillis).toLocalDateTime(TimeZone.UTC).date

    fun toUtcEpochMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
}
