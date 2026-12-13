package com.katarem.yourvitality.ui.meal

import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import okio.IOException
import kotlin.time.Instant

/**
 * In-memory meal log that records every successful add and update. New entries are stamped with [now] and ids in insertion order;
 * set the `fail*` flags to make the next calls throw a storage error.
 */
class FakeMealLogRepository(
    initial: List<MealEntry> = emptyList(),
    var now: Instant = Instant.parse("2027-01-04T09:00:00Z"),
) : MealLogRepository {
    val stored = MutableStateFlow(initial)
    val savedEntries = mutableListOf<MealEntry>()
    val deletedIds = mutableListOf<Long>()
    val requestedDates = mutableListOf<LocalDate>()

    var failOnRead = false
    var failOnSave = false
    var failOnDelete = false

    override fun entriesOn(date: LocalDate): Flow<List<MealEntry>> =
        flow {
            requestedDates += date
            if (failOnRead) throw IOException("read failed")
            stored.collect { entries -> emit(entries.filter { it.date == date }.sortedBy { it.loggedAt }) }
        }

    override suspend fun entry(id: Long): MealEntry? {
        if (failOnRead) throw IOException("read failed")
        return stored.value.firstOrNull { it.id == id }
    }

    override suspend fun add(entry: MealEntry): Long {
        if (failOnSave) throw IOException("save failed")
        savedEntries += entry
        val current = stored.value
        val id = (current.maxOfOrNull { it.id } ?: 0L) + 1
        stored.value = current + entry.copy(id = id, loggedAt = now)
        return id
    }

    override suspend fun update(entry: MealEntry): Boolean {
        if (failOnSave) throw IOException("save failed")
        val current = stored.value
        val existing = current.firstOrNull { it.id == entry.id } ?: return false
        savedEntries += entry
        stored.value = current.map { if (it.id == entry.id) entry.copy(loggedAt = existing.loggedAt) else it }
        return true
    }

    override suspend fun delete(id: Long): Boolean {
        if (failOnDelete) throw IOException("delete failed")
        deletedIds += id
        val current = stored.value
        stored.value = current.filterNot { it.id == id }
        return current.any { it.id == id }
    }
}
