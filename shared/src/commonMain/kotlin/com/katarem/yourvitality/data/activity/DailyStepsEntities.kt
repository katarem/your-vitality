package com.katarem.yourvitality.data.activity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Steps counted on a day; [localDate] is the ISO-8601 calendar date (`yyyy-MM-dd`). */
@Entity(tableName = "daily_steps")
data class DailyStepsEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "steps") val steps: Long,
)

/** The last step counter reading, the baseline of the next one. A single row with [id] [SINGLE_ROW_ID]. */
@Entity(tableName = "step_counter_readings")
data class StepCounterReadingEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Int = SINGLE_ROW_ID,
    @ColumnInfo(name = "counter") val counter: Long,
    @ColumnInfo(name = "boot_count") val bootCount: Int,
    @ColumnInfo(name = "read_at_epoch_ms") val readAtEpochMs: Long,
) {
    companion object {
        const val SINGLE_ROW_ID = 0
    }
}
