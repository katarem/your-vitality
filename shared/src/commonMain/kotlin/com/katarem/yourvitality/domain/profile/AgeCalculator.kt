package com.katarem.yourvitality.domain.profile

import kotlinx.datetime.LocalDate
import kotlinx.datetime.yearsUntil

object AgeCalculator {
    /** Completed years between [birthDate] and [today]; a 29 February birthday completes on 1 March. */
    fun ageInYears(
        birthDate: LocalDate,
        today: LocalDate,
    ): Int = birthDate.yearsUntil(today)
}
