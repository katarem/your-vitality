package com.katarem.yourvitality.data.activity

import androidx.sqlite.SQLiteException
import com.katarem.yourvitality.domain.activity.DailyStepsRepository
import com.katarem.yourvitality.domain.activity.StepCounterReading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import okio.IOException
import kotlin.time.Clock

/**
 * Room-backed daily steps. SQLite failures are rethrown as [IOException], like every other repository. Room runs
 * queries on its configured query dispatcher (main-safe).
 */
class RoomDailyStepsRepository(
    private val dao: DailyStepsDao,
    private val clock: Clock,
) : DailyStepsRepository {
    // A day never holds more steps than an Int can count; clamped so a corrupt value cannot overflow.
    override fun stepsOn(date: LocalDate): Flow<Int> =
        dao
            .observeSteps(date.toString())
            .map { steps -> (steps ?: 0).coerceIn(0, Int.MAX_VALUE.toLong()).toInt() }
            .catch { error -> throw if (error is SQLiteException) error.toStorageError() else error }

    override suspend fun record(
        reading: StepCounterReading,
        date: LocalDate,
    ) = storageCall { dao.record(reading, date.toString(), clock.now().toEpochMilliseconds()) }

    override suspend fun clearLastReading() = storageCall { dao.clearLastReading() }

    private inline fun <T> storageCall(block: () -> T): T =
        try {
            block()
        } catch (error: SQLiteException) {
            throw error.toStorageError()
        }

    private fun SQLiteException.toStorageError(): IOException = IOException("Step storage failed: $message", this)
}
