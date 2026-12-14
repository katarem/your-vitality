package com.katarem.yourvitality.data.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.katarem.yourvitality.data.activity.DailyStepsDao
import com.katarem.yourvitality.data.activity.DailyStepsEntity
import com.katarem.yourvitality.data.activity.StepCounterReadingEntity
import com.katarem.yourvitality.data.meal.MealEntryDao
import com.katarem.yourvitality.data.meal.MealEntryEntity
import com.katarem.yourvitality.data.workout.ExerciseEntity
import com.katarem.yourvitality.data.workout.TrainingDayEntity
import com.katarem.yourvitality.data.workout.WorkoutCompletionDao
import com.katarem.yourvitality.data.workout.WorkoutCompletionEntity
import com.katarem.yourvitality.data.workout.WorkoutPlanDao
import com.katarem.yourvitality.data.workout.WorkoutPlanEntity

/**
 * The single on-device app database. Later features add their tables here with a migration;
 * the schema of every version is exported to `shared/schemas` and committed.
 *
 * Versions: 1 workout plans; 2 adds the meal log (`meal_entries`); 3 adds the workout completions
 * (`workout_completions`); 4 adds the daily steps (`daily_steps`, `step_counter_readings`). Every addition is
 * additive, so Room generates the migrations.
 */
@Database(
    entities = [
        WorkoutPlanEntity::class,
        TrainingDayEntity::class,
        ExerciseEntity::class,
        MealEntryEntity::class,
        WorkoutCompletionEntity::class,
        DailyStepsEntity::class,
        StepCounterReadingEntity::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class YourVitalityDatabase : RoomDatabase() {
    abstract fun workoutPlanDao(): WorkoutPlanDao

    abstract fun mealEntryDao(): MealEntryDao

    abstract fun workoutCompletionDao(): WorkoutCompletionDao

    abstract fun dailyStepsDao(): DailyStepsDao
}
