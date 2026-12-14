package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkoutStreakTest {
    // Monday, Wednesday and Friday; 2027-01-04 is a Monday.
    private val mondayWednesdayFriday = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    @Test
    fun noCompletionsIsNoStreak() {
        assertEquals(0, WorkoutStreak.of(mondayWednesdayFriday, emptySet(), today = LocalDate(2027, 1, 13)))
    }

    @Test
    fun countsConsecutiveCompletedTrainingDaysSkippingRestDays() {
        val completed = setOf(LocalDate(2027, 1, 8), LocalDate(2027, 1, 11), LocalDate(2027, 1, 13))

        // Wednesday 13th done, Monday 11th done, Friday 8th done, Wednesday 6th missed.
        assertEquals(3, WorkoutStreak.of(mondayWednesdayFriday, completed, today = LocalDate(2027, 1, 13)))
    }

    @Test
    fun todayStillPendingDoesNotBreakTheStreak() {
        val completed = setOf(LocalDate(2027, 1, 8), LocalDate(2027, 1, 11))

        assertEquals(2, WorkoutStreak.of(mondayWednesdayFriday, completed, today = LocalDate(2027, 1, 13)))
    }

    @Test
    fun aRestDayTodayKeepsTheStreak() {
        val completed = setOf(LocalDate(2027, 1, 11), LocalDate(2027, 1, 13))

        // Thursday 14th is a rest day.
        assertEquals(2, WorkoutStreak.of(mondayWednesdayFriday, completed, today = LocalDate(2027, 1, 14)))
    }

    @Test
    fun aMissedPastTrainingDayResetsTheStreak() {
        // Monday 11th done, Wednesday 13th missed, today Friday 15th pending.
        val completed = setOf(LocalDate(2027, 1, 11))

        assertEquals(0, WorkoutStreak.of(mondayWednesdayFriday, completed, today = LocalDate(2027, 1, 15)))
    }

    @Test
    fun completionsOnRestDaysNeitherCountNorBreak() {
        // Tuesday 12th is not a training day of the plan (e.g. the plan changed since).
        val completed = setOf(LocalDate(2027, 1, 11), LocalDate(2027, 1, 12), LocalDate(2027, 1, 13))

        assertEquals(2, WorkoutStreak.of(mondayWednesdayFriday, completed, today = LocalDate(2027, 1, 13)))
    }

    @Test
    fun theStreakCrossesWeeks() {
        val everyTrainingDay =
            (4..29)
                .map { LocalDate(2027, 1, it) }
                .filter { it.dayOfWeek in mondayWednesdayFriday }
                .toSet()

        assertEquals(12, WorkoutStreak.of(mondayWednesdayFriday, everyTrainingDay, today = LocalDate(2027, 1, 29)))
    }

    @Test
    fun noTrainingDaysIsNoStreak() {
        assertEquals(0, WorkoutStreak.of(emptySet(), setOf(LocalDate(2027, 1, 13)), today = LocalDate(2027, 1, 13)))
    }
}
