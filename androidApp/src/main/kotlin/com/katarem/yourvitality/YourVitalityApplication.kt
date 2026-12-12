package com.katarem.yourvitality

import android.app.Application
import com.katarem.yourvitality.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class YourVitalityApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@YourVitalityApplication)
            modules(appModule)
        }
    }
}
