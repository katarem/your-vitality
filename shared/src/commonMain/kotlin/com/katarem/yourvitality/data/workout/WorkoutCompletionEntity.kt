package com.katarem.yourvitality.data.workout

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A day on which the user completed their workout; [localDate] is the ISO-8601 calendar date (`yyyy-MM-dd`). */
@Entity(tableName = "workout_completions")
data class WorkoutCompletionEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "completed_at_epoch_ms") val completedAtEpochMs: Long,
)
