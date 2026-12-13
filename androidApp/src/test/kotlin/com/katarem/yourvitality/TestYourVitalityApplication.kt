package com.katarem.yourvitality

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.data.update.ReleasesSource
import com.katarem.yourvitality.di.USER_PROFILE_DATASTORE_FILE
import com.katarem.yourvitality.di.UserProfileDataStore
import com.katarem.yourvitality.domain.update.UpdateInstaller
import com.katarem.yourvitality.platform.TimeZoneProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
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
 * plus [testOverridesModule], with a fixed clock and time zone, a fresh DataStore file and a fresh in-memory
 * database per test. Robolectric calls [onTerminate] after each test, which closes the database, stops the
 * DataStore and deletes its directory.
 */
class TestYourVitalityApplication : YourVitalityApplication() {
    private val dataStoreDirectory: File = Files.createTempDirectory("your-vitality-test").toFile()

    // Owned by the application rather than by Koin so onTerminate can cancel it.
    private val dataStoreScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // The bundled driver's natives cannot load on the Robolectric host JVM, so tests use the framework driver.
    private val inMemoryDatabase =
        lazy {
            Room
                .inMemoryDatabaseBuilder<YourVitalityDatabase>(this)
                .setDriver(AndroidSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
        }

    /** DataStore file of this test; a new temporary directory is created for every application instance. */
    val userProfileFile: File = dataStoreDirectory.resolve(USER_PROFILE_DATASTORE_FILE)

    override val allowKoinOverrides: Boolean = true

    /** GitHub releases JSON the updater reads; no releases unless a test sets it before the activity starts. */
    var releasesJson: String = "[]"

    val updateInstaller = FakeUpdateInstaller()

    override fun onCreate() {
        // A test that forgot stopKoin() must not break the next one.
        stopKoin()
        super.onCreate()
    }

    override fun onTerminate() {
        if (inMemoryDatabase.isInitialized()) inMemoryDatabase.value.close()
        // Wait for the DataStore to stop so no pending write recreates the file after the directory is deleted.
        runBlocking { dataStoreScope.coroutineContext.job.cancelAndJoin() }
        check(dataStoreDirectory.deleteRecursively()) { "Could not delete $dataStoreDirectory" }
        super.onTerminate()
    }

    override fun koinModules(): List<Module> = super.koinModules() + testOverridesModule()

    private fun testOverridesModule(): Module =
        module {
            single<Clock> { FixedClock(FIXED_NOW) }
            single<TimeZoneProvider> { TimeZoneProvider { FIXED_TIME_ZONE } }
            single<DataStore<Preferences>>(UserProfileDataStore) {
                PreferenceDataStoreFactory.createWithPath(scope = dataStoreScope) { userProfileFile.toOkioPath() }
            }
            single<YourVitalityDatabase> { inMemoryDatabase.value }
            // No test reaches the network: the updater sees a fixed list of releases and a fake installer.
            single<ReleasesSource> { ReleasesSource { releasesJson } }
            single<UpdateInstaller> { updateInstaller }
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
