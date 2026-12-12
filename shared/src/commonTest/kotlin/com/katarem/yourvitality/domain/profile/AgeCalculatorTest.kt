package com.katarem.yourvitality.domain.profile

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class AgeCalculatorTest {
    @Test
    fun ageDoesNotIncreaseTheDayBeforeTheBirthday() {
        assertEquals(29, AgeCalculator.ageInYears(LocalDate(1996, 6, 15), today = LocalDate(2026, 6, 14)))
    }

    @Test
    fun ageIncreasesOnTheBirthday() {
        assertEquals(30, AgeCalculator.ageInYears(LocalDate(1996, 6, 15), today = LocalDate(2026, 6, 15)))
    }

    @Test
    fun leapDayBirthdayIsNotCompletedOn28FebruaryOfACommonYear() {
        assertEquals(26, AgeCalculator.ageInYears(LocalDate(2000, 2, 29), today = LocalDate(2027, 2, 28)))
    }

    @Test
    fun leapDayBirthdayIsCompletedOn1MarchOfACommonYear() {
        assertEquals(27, AgeCalculator.ageInYears(LocalDate(2000, 2, 29), today = LocalDate(2027, 3, 1)))
    }
}
