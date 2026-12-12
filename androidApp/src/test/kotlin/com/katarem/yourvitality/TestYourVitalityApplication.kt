package com.katarem.yourvitality

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.katarem.yourvitality.di.USER_PROFILE_DATASTORE_FILE
import com.katarem.yourvitality.di.UserProfileDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.TimeZone
import okio.Path.Companion.toOkioPath
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File
import java.nio.file.Files
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Application used by every Robolectric test (see `robolectric.properties`): the real app modules
 * plus [testOverridesModule], with a fixed clock and time zone and a fresh DataStore file per test.
 */
class TestYourVitalityApplication : YourVitalityApplication() {
    /** DataStore file of this test; a new temporary directory is created for every application instance. */
    val userProfileFile: File =
        Files
            .createTempDirectory("your-vitality-test")
            .toFile()
            .apply { deleteOnExit() }
            .resolve(USER_PROFILE_DATASTORE_FILE)

    override val allowKoinOverrides: Boolean = true

    override fun onCreate() {
        // A test that forgot stopKoin() must not break the next one.
        stopKoin()
        super.onCreate()
    }

    override fun koinModules(): List<Module> = super.koinModules() + testOverridesModule()

    private fun testOverridesModule(): Module =
        module {
            single<Clock> { FixedClock(FIXED_NOW) }
            single<() -> TimeZone> { { FIXED_TIME_ZONE } }
            single<DataStore<Preferences>>(UserProfileDataStore) {
                PreferenceDataStoreFactory.createWithPath(
                    scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
                ) { userProfileFile.toOkioPath() }
            }
        }

    private class FixedClock(
        private val now: Instant,
    ) : Clock {
        override fun now(): Instant = now
    }

    companion object {
        /** Monday 2027-01-04 10:00 in Madrid. */
        val FIXED_NOW: Instant = Instant.parse("2027-01-04T09:00:00Z")
        val FIXED_TIME_ZONE: TimeZone = TimeZone.of("Europe/Madrid")
    }
}
