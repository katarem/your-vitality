package com.katarem.yourvitality.di

import com.katarem.yourvitality.data.update.GitHubUpdateRepository
import com.katarem.yourvitality.domain.update.UpdateRepository
import com.katarem.yourvitality.ui.update.UpdatesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * In-app updates. The platform module provides the `ReleasesSource` and the `UpdateInstaller`; the app entry point
 * provides the `InstalledBuild`, which decides the update channel.
 */
val updatesModule =
    module {
        single<UpdateRepository> { GitHubUpdateRepository(source = get(), installed = get()) }
        viewModel { UpdatesViewModel(installed = get(), repository = get(), installer = get()) }
    }
