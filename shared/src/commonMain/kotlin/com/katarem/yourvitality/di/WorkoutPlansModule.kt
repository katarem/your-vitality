package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.data.workout.RoomWorkoutPlanRepository
import com.katarem.yourvitality.data.workout.WorkoutPlanDao
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import org.koin.dsl.module

/** Workout plans; the [YourVitalityDatabase] itself is provided by the platform module. */
val workoutPlansModule =
    module {
        single<WorkoutPlanDao> { get<YourVitalityDatabase>().workoutPlanDao() }
        single<WorkoutPlanRepository> { RoomWorkoutPlanRepository(dao = get(), clock = get()) }
    }
