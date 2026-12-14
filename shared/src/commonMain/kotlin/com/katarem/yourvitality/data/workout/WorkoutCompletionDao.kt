package com.katarem.yourvitality.data.workout

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutCompletionDao {
    @Query("SELECT local_date FROM workout_completions")
    fun observeCompletedDates(): Flow<List<String>>

    // Ignoring the conflict keeps the first completion instant when the same day is marked twice.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletion(completion: WorkoutCompletionEntity)

    @Query("DELETE FROM workout_completions WHERE local_date = :localDate")
    suspend fun deleteCompletion(localDate: String)
}
