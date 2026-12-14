package com.katarem.yourvitality.di

import com.katarem.yourvitality.ui.home.HomeViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val homeModule =
    module {
        viewModel {
            HomeViewModel(
                repository = get(),
                completionRepository = get(),
                mealLogRepository = get(),
                profileRepository = get(),
                stepTracking = get(),
                stepsRepository = get(),
                activityReader = get(),
                clock = get(),
                timeZoneProvider = get(),
            )
        }
    }
