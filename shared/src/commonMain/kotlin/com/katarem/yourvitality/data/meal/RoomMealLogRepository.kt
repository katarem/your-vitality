package com.katarem.yourvitality.data.meal

import androidx.sqlite.SQLiteException
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import okio.IOException
import kotlin.time.Clock

/**
 * Room-backed meal log. SQLite failures are rethrown as [IOException], like every other repository.
 * Room runs queries on its configured query dispatcher (main-safe).
 */
class RoomMealLogRepository(
    private val dao: MealEntryDao,
    private val clock: Clock,
) : MealLogRepository {
    override fun entriesOn(date: LocalDate): Flow<List<MealEntry>> =
        dao
            .observeEntriesOn(date.toString())
            .map { entries -> entries.map { it.toMealEntry() } }
            .catch { error -> throw if (error is SQLiteException) error.toStorageError() else error }

    override suspend fun entry(id: Long): MealEntry? = storageCall { dao.findEntry(id)?.toMealEntry() }

    override suspend fun add(entry: MealEntry): Long =
        storageCall { dao.insertEntry(entry.toNewEntity(loggedAt = clock.now())) }

    override suspend fun update(entry: MealEntry): Boolean =
        storageCall {
            dao.updateEntry(
                id = entry.id,
                localDate = entry.date.toString(),
                mealType = entry.mealType.name,
                name = entry.name,
                kcal = entry.kcal,
            ) > 0
        }

    override suspend fun delete(id: Long): Boolean = storageCall { dao.deleteEntry(id) > 0 }

    private inline fun <T> storageCall(block: () -> T): T =
        try {
            block()
        } catch (error: SQLiteException) {
            throw error.toStorageError()
        }

    private fun SQLiteException.toStorageError(): IOException = IOException("Meal log storage failed: $message", this)
}
