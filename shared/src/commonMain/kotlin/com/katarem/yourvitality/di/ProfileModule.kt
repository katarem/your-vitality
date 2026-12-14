package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.profile.DataStoreUserProfileRepository
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.ui.profile.ProfileViewModel
import kotlinx.coroutines.flow.map
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val profileModule =
    module {
        single<UserProfileRepository> { DataStoreUserProfileRepository(dataStore = get(UserProfileDataStore)) }
        viewModel {
            ProfileViewModel(
                repository = get(),
                clock = get(),
                timeZoneProvider = get(),
                activityMeasuredChanges = get<StepTracking>().status.map { it.isActive },
            )
        }
    }
