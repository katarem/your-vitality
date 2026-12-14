package com.katarem.yourvitality.data.workout

import androidx.sqlite.SQLiteException
import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import okio.IOException
import kotlin.time.Clock

/**
 * Room-backed workout completions. SQLite failures are rethrown as [IOException], like every other repository.
 * Room runs queries on its configured query dispatcher (main-safe).
 */
class RoomWorkoutCompletionRepository(
    private val dao: WorkoutCompletionDao,
    private val clock: Clock,
) : WorkoutCompletionRepository {
    // Only the app writes local_date, so every stored value parses.
    override val completedDates: Flow<Set<LocalDate>> =
        dao
            .observeCompletedDates()
            .map { dates -> dates.mapTo(mutableSetOf(), LocalDate::parse) }
            .catch { error -> throw if (error is SQLiteException) error.toStorageError() else error }

    override suspend fun markCompleted(date: LocalDate) =
        storageCall {
            dao.insertCompletion(
                WorkoutCompletionEntity(
                    localDate = date.toString(),
                    completedAtEpochMs = clock.now().toEpochMilliseconds(),
                ),
            )
        }

    override suspend fun unmarkCompleted(date: LocalDate) = storageCall { dao.deleteCompletion(date.toString()) }

    private inline fun <T> storageCall(block: () -> T): T =
        try {
            block()
        } catch (error: SQLiteException) {
            throw error.toStorageError()
        }

    private fun SQLiteException.toStorageError(): IOException =
        IOException("Workout completion storage failed: $message", this)
}
