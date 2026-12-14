package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** A training day of the current week and whether the user completed it. */
data class TrainingDayProgress(
    val date: LocalDate,
    val status: TrainingDayStatus,
)

enum class TrainingDayStatus {
    DONE,

    /** A past training day that was not completed. */
    MISSED,

    /** Today, not completed yet, or a later day of the week. */
    PENDING,
}

object WeekProgress {
    private const val DAYS_PER_WEEK = 7

    /** The training days of [today]'s ISO week (Monday to Sunday), in order, with their status. */
    fun of(
        trainingWeekdays: Set<DayOfWeek>,
        completedDates: Set<LocalDate>,
        today: LocalDate,
    ): List<TrainingDayProgress> {
        val monday = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
        return (0 until DAYS_PER_WEEK)
            .map { offset -> monday.plus(offset, DateTimeUnit.DAY) }
            .filter { it.dayOfWeek in trainingWeekdays }
            .map { date ->
                val status =
                    when {
                        date in completedDates -> TrainingDayStatus.DONE
                        date < today -> TrainingDayStatus.MISSED
                        else -> TrainingDayStatus.PENDING
                    }
                TrainingDayProgress(date = date, status = status)
            }
    }
}
