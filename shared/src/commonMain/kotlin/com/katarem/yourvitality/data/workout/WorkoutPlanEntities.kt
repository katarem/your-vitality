package com.katarem.yourvitality.data.workout

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms") val updatedAtEpochMs: Long,
)

/** A weekday of a plan, stored as its ISO number (1 = Monday ... 7 = Sunday). */
@Entity(
    tableName = "training_days",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["plan_id", "iso_day_of_week"], unique = true)],
)
data class TrainingDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "plan_id") val planId: Long,
    @ColumnInfo(name = "iso_day_of_week") val isoDayOfWeek: Int,
)

/** An exercise of a training day; a `null` [weightKg] means bodyweight. */
@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(
            entity = TrainingDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["training_day_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["training_day_id"])],
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "training_day_id") val trainingDayId: Long,
    val position: Int,
    val name: String,
    val sets: Int,
    val reps: Int,
    @ColumnInfo(name = "weight_kg") val weightKg: Double?,
)

data class TrainingDayWithExercises(
    @Embedded val day: TrainingDayEntity,
    @Relation(parentColumn = "id", entityColumn = "training_day_id")
    val exercises: List<ExerciseEntity>,
)

data class PlanWithDays(
    @Embedded val plan: WorkoutPlanEntity,
    @Relation(entity = TrainingDayEntity::class, parentColumn = "id", entityColumn = "plan_id")
    val days: List<TrainingDayWithExercises>,
)
