package com.katarem.yourvitality.di

import org.koin.core.module.Module

/**
 * Platform-independent feature modules. The platform module (clock, time zone, dispatchers, storage, database,
 * update download and install, step sensor) is added by each app entry point, e.g. `androidPlatformModule`.
 */
val appModules: List<Module> =
    listOf(
        homeModule,
        profileModule,
        workoutPlansModule,
        mealLogModule,
        updatesModule,
        remindersModule,
        activityModule,
    )
