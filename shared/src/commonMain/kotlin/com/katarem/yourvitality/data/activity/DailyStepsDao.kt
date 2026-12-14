package com.katarem.yourvitality.data.activity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.katarem.yourvitality.domain.activity.StepCounterReading
import kotlinx.coroutines.flow.Flow

@Dao
abstract class DailyStepsDao {
    @Query("SELECT steps FROM daily_steps WHERE local_date = :localDate")
    abstract fun observeSteps(localDate: String): Flow<Long?>

    /** Adds the steps since the stored reading to [localDate] and stores [reading] as the new last one. */
    @Transaction
    open suspend fun record(
        reading: StepCounterReading,
        localDate: String,
        nowEpochMs: Long,
    ) {
        val previous = lastReading()?.let { StepCounterReading(counter = it.counter, bootCount = it.bootCount) }
        val steps = reading.stepsSince(previous)
        if (steps > 0) {
            insertDayIfMissing(DailyStepsEntity(localDate = localDate, steps = 0))
            addSteps(localDate, steps)
        }
        saveLastReading(
            StepCounterReadingEntity(
                counter = reading.counter,
                bootCount = reading.bootCount,
                readAtEpochMs = nowEpochMs,
            ),
        )
    }

    @Query("DELETE FROM step_counter_readings")
    abstract suspend fun clearLastReading()

    @Query("SELECT * FROM step_counter_readings WHERE id = ${StepCounterReadingEntity.SINGLE_ROW_ID}")
    protected abstract suspend fun lastReading(): StepCounterReadingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun saveLastReading(reading: StepCounterReadingEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertDayIfMissing(day: DailyStepsEntity)

    @Query("UPDATE daily_steps SET steps = steps + :steps WHERE local_date = :localDate")
    protected abstract suspend fun addSteps(
        localDate: String,
        steps: Long,
    )
}
