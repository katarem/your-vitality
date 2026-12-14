package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WeekProgressTest {
    private val mondayWednesdayFriday = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    @Test
    fun listsTheTrainingDaysOfTheIsoWeekWithTheirStatus() {
        // Today is Wednesday 2027-01-13: Monday 11th missed, today done, Friday 15th still to come.
        val progress =
            WeekProgress.of(mondayWednesdayFriday, setOf(LocalDate(2027, 1, 13)), today = LocalDate(2027, 1, 13))

        assertEquals(
            listOf(
                TrainingDayProgress(LocalDate(2027, 1, 11), TrainingDayStatus.MISSED),
                TrainingDayProgress(LocalDate(2027, 1, 13), TrainingDayStatus.DONE),
                TrainingDayProgress(LocalDate(2027, 1, 15), TrainingDayStatus.PENDING),
            ),
            progress,
        )
    }

    @Test
    fun todayNotDoneYetIsPending() {
        val progress = WeekProgress.of(mondayWednesdayFriday, emptySet(), today = LocalDate(2027, 1, 11))

        assertEquals(TrainingDayStatus.PENDING, progress.first().status)
    }

    @Test
    fun onSundayTheWeekStillStartsOnMonday() {
        val progress =
            WeekProgress.of(
                setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY),
                setOf(LocalDate(2027, 1, 11)),
                today = LocalDate(2027, 1, 17),
            )

        assertEquals(
            listOf(
                TrainingDayProgress(LocalDate(2027, 1, 11), TrainingDayStatus.DONE),
                TrainingDayProgress(LocalDate(2027, 1, 17), TrainingDayStatus.PENDING),
            ),
            progress,
        )
    }

    @Test
    fun completionsFromOtherWeeksAreIgnored() {
        val progress =
            WeekProgress.of(mondayWednesdayFriday, setOf(LocalDate(2027, 1, 8)), today = LocalDate(2027, 1, 11))

        assertEquals(TrainingDayStatus.PENDING, progress.first().status)
        assertEquals(3, progress.size)
    }
}
