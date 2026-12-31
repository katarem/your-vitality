package com.katarem.yourvitality

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.data.update.ReleasesSource
import com.katarem.yourvitality.di.ApplicationScope
import com.katarem.yourvitality.di.DishClassifier
import com.katarem.yourvitality.di.EverydayFoodClassifier
import com.katarem.yourvitality.di.REMINDER_SETTINGS_DATASTORE_FILE
import com.katarem.yourvitality.di.ReminderSettingsDataStore
import com.katarem.yourvitality.di.STEP_TRACKING_DATASTORE_FILE
import com.katarem.yourvitality.di.StepTrackingDataStore
import com.katarem.yourvitality.di.USER_PROFILE_DATASTORE_FILE
import com.katarem.yourvitality.di.UserProfileDataStore
import com.katarem.yourvitality.domain.food.FoodImageClassifier
import com.katarem.yourvitality.domain.update.UpdateInstaller
import com.katarem.yourvitality.food.FakeFoodImageClassifier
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
 * plus [testOverridesModule], with a clock and time zone fixed unless a test moves them ([now], [timeZone]), fresh
 * DataStore files, a fresh in-memory database per test and fake food models ([foodClassifier], [everydayFoodClassifier]). Robolectric calls
 * [onTerminate] after each test, which stops the work still running in the application scope, closes the database,
 * stops the DataStores and deletes their directory.
 */
open class TestYourVitalityApplication : YourVitalityApplication() {
    private val dataStoreDirectory: File = Files.createTempDirectory("your-vitality-test").toFile()

    // Owned by the application rather than by Koin so onTerminate can cancel them.
    private val dataStoreScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val applicationScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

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

    /** Reminder settings DataStore file of this test. */
    val reminderSettingsFile: File = dataStoreDirectory.resolve(REMINDER_SETTINGS_DATASTORE_FILE)

    /** Step tracking settings DataStore file of this test. */
    val stepTrackingFile: File = dataStoreDirectory.resolve(STEP_TRACKING_DATASTORE_FILE)

    /** What the app's clock reads; tests may move it forward, e.g. to the time of a reminder. */
    @Volatile
    var now: Instant = FIXED_NOW

    /** The user's time zone; tests may change it, e.g. to simulate travelling. */
    @Volatile
    var timeZone: TimeZone = FIXED_TIME_ZONE

    override val allowKoinOverrides: Boolean = true

    /** GitHub releases JSON the updater reads; no releases unless a test sets it before the activity starts. */
    var releasesJson: String = "[]"

    val updateInstaller = FakeUpdateInstaller()

    /** Replace the LiteRT models; photos are still decoded, cropped and scaled by the real recognizer. */
    val foodClassifier = FakeFoodImageClassifier.dishes()
    val everydayFoodClassifier = FakeFoodImageClassifier.everydayFoods()

    override fun onCreate() {
        // A test that forgot stopKoin() must not break the next one.
        stopKoin()
        super.onCreate()
    }

    override fun onTerminate() {
        // Reminder work (app-start sync, receivers) reads the DataStores and the database, so it stops first.
        runBlocking { applicationScope.coroutineContext.job.cancelAndJoin() }
        if (inMemoryDatabase.isInitialized()) inMemoryDatabase.value.close()
        // Wait for the DataStores to stop so no pending write recreates the file after the directory is deleted.
        runBlocking { dataStoreScope.coroutineContext.job.cancelAndJoin() }
        check(dataStoreDirectory.deleteRecursively()) { "Could not delete $dataStoreDirectory" }
        super.onTerminate()
    }

    override fun koinModules(): List<Module> = super.koinModules() + testOverridesModule()

    private fun testOverridesModule(): Module =
        module {
            single<Clock> { TestClock() }
            single<TimeZoneProvider> { TimeZoneProvider { timeZone } }
            single<DataStore<Preferences>>(UserProfileDataStore) {
                PreferenceDataStoreFactory.createWithPath(scope = dataStoreScope) { userProfileFile.toOkioPath() }
            }
            single<DataStore<Preferences>>(ReminderSettingsDataStore) {
                PreferenceDataStoreFactory.createWithPath(scope = dataStoreScope) { reminderSettingsFile.toOkioPath() }
            }
            single<DataStore<Preferences>>(StepTrackingDataStore) {
                PreferenceDataStoreFactory.createWithPath(scope = dataStoreScope) { stepTrackingFile.toOkioPath() }
            }
            single<CoroutineScope>(ApplicationScope) { applicationScope }
            single<YourVitalityDatabase> { inMemoryDatabase.value }
            // No test reaches the network: the updater sees a fixed list of releases and a fake installer.
            single<ReleasesSource> { ReleasesSource { releasesJson } }
            single<UpdateInstaller> { updateInstaller }
            single<FoodImageClassifier>(DishClassifier) { foodClassifier }
            single<FoodImageClassifier>(EverydayFoodClassifier) { everydayFoodClassifier }
        }

    private inner class TestClock : Clock {
        override fun now(): Instant = this@TestYourVitalityApplication.now
    }

    companion object {
        /** Monday 2027-01-04 10:00 in Madrid. */
        val FIXED_NOW: Instant = Instant.parse("2027-01-04T09:00:00Z")
        val FIXED_TIME_ZONE: TimeZone = TimeZone.of("Europe/Madrid")
    }
}
