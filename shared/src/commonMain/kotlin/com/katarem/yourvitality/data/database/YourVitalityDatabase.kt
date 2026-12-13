package com.katarem.yourvitality.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.katarem.yourvitality.data.workout.ExerciseEntity
import com.katarem.yourvitality.data.workout.TrainingDayEntity
import com.katarem.yourvitality.data.workout.WorkoutPlanDao
import com.katarem.yourvitality.data.workout.WorkoutPlanEntity

/**
 * The single on-device app database. Later features add their tables here with a migration;
 * the schema of every version is exported to `shared/schemas` and committed.
 */
@Database(
    entities = [WorkoutPlanEntity::class, TrainingDayEntity::class, ExerciseEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class YourVitalityDatabase : RoomDatabase() {
    abstract fun workoutPlanDao(): WorkoutPlanDao
}
