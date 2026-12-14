package com.katarem.yourvitality.ui.workout

import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import okio.IOException

/** In-memory completions; set the `fail*` flags to make the next calls throw a storage error. */
class FakeWorkoutCompletionRepository(
    initial: Set<LocalDate> = emptySet(),
) : WorkoutCompletionRepository {
    val stored = MutableStateFlow(initial)

    var failOnRead = false
    var failOnWrite = false

    override val completedDates: Flow<Set<LocalDate>> =
        flow {
            if (failOnRead) throw IOException("read failed")
            stored.collect { emit(it) }
        }

    override suspend fun markCompleted(date: LocalDate) {
        if (failOnWrite) throw IOException("write failed")
        stored.update { it + date }
    }

    override suspend fun unmarkCompleted(date: LocalDate) {
        if (failOnWrite) throw IOException("write failed")
        stored.update { it - date }
    }
}
