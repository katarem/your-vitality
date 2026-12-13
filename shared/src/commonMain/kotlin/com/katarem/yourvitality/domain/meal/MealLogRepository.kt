package com.katarem.yourvitality.domain.meal

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Stores the meal entries of each day. Storage failures are reported as `okio.IOException`. */
interface MealLogRepository {
    /** Entries logged on [date], in logging order; emits again whenever they change. */
    fun entriesOn(date: LocalDate): Flow<List<MealEntry>>

    /** The entry with [id], or `null` if it does not exist. */
    suspend fun entry(id: Long): MealEntry?

    /**
     * Inserts the entry when its id is `0` (stamped with the current instant) or updates the existing entry
     * keeping its original logging instant. Returns the entry id.
     */
    suspend fun save(entry: MealEntry): Long

    /** Deletes the entry; returns `false` if no entry had that id. */
    suspend fun delete(id: Long): Boolean
}
