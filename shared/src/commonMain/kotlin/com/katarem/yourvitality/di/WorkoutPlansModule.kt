package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.data.workout.RoomWorkoutCompletionRepository
import com.katarem.yourvitality.data.workout.RoomWorkoutPlanRepository
import com.katarem.yourvitality.data.workout.WorkoutCompletionDao
import com.katarem.yourvitality.data.workout.WorkoutPlanDao
import com.katarem.yourvitality.domain.workout.WorkoutCompletionRepository
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import com.katarem.yourvitality.ui.workout.editor.WorkoutPlanEditorViewModel
import com.katarem.yourvitality.ui.workout.list.WorkoutPlansViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Workout plans and their completions; the [YourVitalityDatabase] itself is provided by the platform module. */
val workoutPlansModule =
    module {
        single<WorkoutPlanDao> { get<YourVitalityDatabase>().workoutPlanDao() }
        single<WorkoutPlanRepository> { RoomWorkoutPlanRepository(dao = get(), clock = get()) }
        single<WorkoutCompletionDao> { get<YourVitalityDatabase>().workoutCompletionDao() }
        single<WorkoutCompletionRepository> { RoomWorkoutCompletionRepository(dao = get(), clock = get()) }
        viewModel { WorkoutPlansViewModel(repository = get()) }
        // The plan id is `null` for a new plan, passed with `parametersOf(planId)`.
        viewModel { params -> WorkoutPlanEditorViewModel(planId = params.getOrNull<Long>(), repository = get()) }
    }
