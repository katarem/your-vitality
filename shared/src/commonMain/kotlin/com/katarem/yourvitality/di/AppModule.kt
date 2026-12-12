package com.katarem.yourvitality.di

import com.katarem.yourvitality.ui.home.HomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule =
    module {
        viewModelOf(::HomeViewModel)
    }
