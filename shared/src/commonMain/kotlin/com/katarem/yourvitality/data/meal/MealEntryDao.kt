package com.katarem.yourvitality.data.meal

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MealEntryDao {
    // The id breaks ties between entries logged within the same millisecond.
    @Query("SELECT * FROM meal_entries WHERE local_date = :localDate ORDER BY logged_at_epoch_ms, id")
    fun observeEntriesOn(localDate: String): Flow<List<MealEntryEntity>>

    @Query("SELECT * FROM meal_entries WHERE id = :id")
    suspend fun findEntry(id: Long): MealEntryEntity?

    @Insert
    suspend fun insertEntry(entry: MealEntryEntity): Long

    /** Changes what the user can edit; the logging instant is kept. Returns the number of updated rows. */
    @Query(
        "UPDATE meal_entries SET local_date = :localDate, meal_type = :mealType, name = :name, kcal = :kcal " +
            "WHERE id = :id",
    )
    suspend fun updateEntry(
        id: Long,
        localDate: String,
        mealType: String,
        name: String,
        kcal: Int,
    ): Int

    @Query("DELETE FROM meal_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long): Int
}
