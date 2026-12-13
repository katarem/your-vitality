package com.katarem.yourvitality.domain.meal

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Stores the meal entries of each day. Storage failures are reported as `okio.IOException`. */
interface MealLogRepository {
    /** Entries logged on [date], in logging order; emits again whenever they change. */
    fun entriesOn(date: LocalDate): Flow<List<MealEntry>>

    /** The entry with [id], or `null` if it does not exist. */
    suspend fun entry(id: Long): MealEntry?

    /** Inserts a new entry, stamped with the current instant, and returns its id. The entry's own id is ignored. */
    suspend fun add(entry: MealEntry): Long

    /**
     * Updates the entry with the same id, keeping its original logging instant; returns `false` if no entry had
     * that id (for example, it was deleted meanwhile).
     */
    suspend fun update(entry: MealEntry): Boolean

    /** Deletes the entry; returns `false` if no entry had that id. */
    suspend fun delete(id: Long): Boolean
}
