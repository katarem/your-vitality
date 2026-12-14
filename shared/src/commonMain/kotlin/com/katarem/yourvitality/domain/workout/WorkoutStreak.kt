package com.katarem.yourvitality.domain.workout

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

object WorkoutStreak {
    /**
     * Counts the consecutive completed training days (weekdays in [trainingWeekdays]) going back from [today].
     * Rest days neither count nor break the streak, and today does not break it while it is still pending, so the
     * streak only drops to 0 once a past training day was missed.
     */
    fun of(
        trainingWeekdays: Set<DayOfWeek>,
        completedDates: Set<LocalDate>,
        today: LocalDate,
    ): Int {
        if (trainingWeekdays.isEmpty()) return 0
        var streak = 0
        var date = today
        // Every iteration either counts a completion or skips a rest day / pending today, and at most six rest days
        // lie between two training days, so the loop ends a week after the oldest completion at the latest.
        while (true) {
            val isTrainingDay = date.dayOfWeek in trainingWeekdays
            when {
                isTrainingDay && date in completedDates -> streak++
                isTrainingDay && date != today -> return streak
            }
            date = date.minus(1, DateTimeUnit.DAY)
        }
    }
}
