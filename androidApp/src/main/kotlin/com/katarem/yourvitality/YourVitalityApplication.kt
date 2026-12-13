package com.katarem.yourvitality

import android.app.Application
import com.katarem.yourvitality.di.androidPlatformModule
import com.katarem.yourvitality.di.appModules
import com.katarem.yourvitality.domain.update.InstalledBuild
import com.katarem.yourvitality.domain.update.UpdateChannel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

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
    protected open fun koinModules(): List<Module> = appModules + androidPlatformModule + installedBuildModule

    private val installedBuildModule =
        module {
            single {
                InstalledBuild(
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE.toLong(),
                    // Debug builds follow the debug builds CI publishes; release builds follow the releases.
                    channel = if (BuildConfig.DEBUG) UpdateChannel.DEBUG else UpdateChannel.RELEASE,
                )
            }
        }
}
