package com.katarem.yourvitality

import android.app.Application
import com.katarem.yourvitality.di.ApplicationScope
import com.katarem.yourvitality.di.androidPlatformModule
import com.katarem.yourvitality.di.appModules
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.domain.reminder.WorkoutReminders
import com.katarem.yourvitality.domain.update.InstalledBuild
import com.katarem.yourvitality.domain.update.UpdateChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.IOException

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
        syncReminderSchedule()
        syncStepReadingSchedule()
    }

    /**
     * A safety net for a lost reminder alarm, e.g. after the app data was moved to a new device. A missed reminder
     * is not delivered here: Home already shows today's workout.
     */
    @Suppress("SwallowedException")
    private fun syncReminderSchedule() {
        // Resolved now rather than in the coroutine, which may outlive Koin (tests stop it after each test).
        val koin = GlobalContext.get()
        val reminders = koin.get<WorkoutReminders>()
        koin.get<CoroutineScope>(ApplicationScope).launch {
            try {
                reminders.syncSchedule()
            } catch (error: IOException) {
                // Storage could not be read; the next system event or app start tries again.
            }
        }
    }

    /** A safety net for a lost daily step reading alarm, like [syncReminderSchedule]. */
    @Suppress("SwallowedException")
    private fun syncStepReadingSchedule() {
        val koin = GlobalContext.get()
        val stepTracking = koin.get<StepTracking>()
        koin.get<CoroutineScope>(ApplicationScope).launch {
            try {
                stepTracking.syncSchedule()
            } catch (error: IOException) {
                // Storage could not be read; the next system event or app start tries again.
            }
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
