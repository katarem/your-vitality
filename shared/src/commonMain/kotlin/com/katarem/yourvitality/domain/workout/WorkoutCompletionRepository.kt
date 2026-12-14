package com.katarem.yourvitality.domain.workout

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Remembers the calendar days (in the user's time zone) on which the user completed their workout. A completion is
 * a date only, not tied to a plan, so the streak is always judged against the currently active plan.
 * Storage failures are reported as `okio.IOException`.
 */
interface WorkoutCompletionRepository {
    val completedDates: Flow<Set<LocalDate>>

    /** Records [date] as completed; recording an already completed date changes nothing. */
    suspend fun markCompleted(date: LocalDate)

    /** Forgets the completion of [date], if any. */
    suspend fun unmarkCompleted(date: LocalDate)
}
