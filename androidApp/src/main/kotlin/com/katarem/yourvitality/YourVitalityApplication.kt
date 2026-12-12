package com.katarem.yourvitality

import android.app.Application
import com.katarem.yourvitality.di.androidPlatformModule
import com.katarem.yourvitality.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module

open class YourVitalityApplication : Application() {
    /** Production fails fast on duplicated definitions; tests enable it to swap platform dependencies. */
    protected open val allowKoinOverrides: Boolean = false

    override fun onCreate() {
        super.onCreate()
        startKoin {
            allowOverride(allowKoinOverrides)
            androidContext(this@YourVitalityApplication)
            modules(koinModules())
        }
    }

    /** Modules loaded at start-up, in order; later modules may override earlier ones if allowed. */
    protected open fun koinModules(): List<Module> = appModules + androidPlatformModule
}
