package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.activity.DailyStepsDao
import com.katarem.yourvitality.data.activity.DataStoreStepTrackingSettingsRepository
import com.katarem.yourvitality.data.activity.RoomDailyStepsRepository
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.domain.activity.DailyActivityReader
import com.katarem.yourvitality.domain.activity.DailyStepsRepository
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.domain.activity.StepTrackingSettingsRepository
import com.katarem.yourvitality.ui.activity.StepTrackingViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Step counting and the measured activity of each day. The platform module provides the step tracking DataStore, the
 * step sensor, the activity recognition permission and the reading alarm scheduler.
 */
val activityModule =
    module {
        single<DailyStepsDao> { get<YourVitalityDatabase>().dailyStepsDao() }
        single<DailyStepsRepository> { RoomDailyStepsRepository(dao = get(), clock = get()) }
        single<StepTrackingSettingsRepository> {
            DataStoreStepTrackingSettingsRepository(dataStore = get(StepTrackingDataStore))
        }
        single {
            StepTracking(
                settingsRepository = get(),
                stepsRepository = get(),
                sensor = get(),
                permission = get(),
                scheduler = get(),
                clock = get(),
                timeZoneProvider = get(),
            )
        }
        single {
            DailyActivityReader(
                stepTracking = get(),
                stepsRepository = get(),
                planRepository = get(),
                completionRepository = get(),
            )
        }
        viewModel { StepTrackingViewModel(stepTracking = get(), permission = get()) }
    }
