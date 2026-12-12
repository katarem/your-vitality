package com.katarem.yourvitality.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import okio.Path.Companion.toOkioPath
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import kotlin.time.Clock

/** File name of the profile DataStore inside the app private `filesDir` (excluded from cloud backup). */
const val USER_PROFILE_DATASTORE_FILE = "user_profile.preferences_pb"

val androidPlatformModule =
    module {
        single<Clock> { Clock.System }
        // Read on every call so a time zone change is picked up without restarting the app.
        single<TimeZoneProvider> { TimeZoneProvider { TimeZone.currentSystemDefault() } }
        single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
        single<DataStore<Preferences>>(UserProfileDataStore) {
            val ioDispatcher = get<CoroutineDispatcher>(IoDispatcher)
            PreferenceDataStoreFactory.createWithPath(scope = CoroutineScope(ioDispatcher + SupervisorJob())) {
                androidContext().filesDir.resolve(USER_PROFILE_DATASTORE_FILE).toOkioPath()
            }
        }
    }
