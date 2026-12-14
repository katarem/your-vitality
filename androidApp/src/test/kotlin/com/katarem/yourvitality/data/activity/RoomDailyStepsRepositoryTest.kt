package com.katarem.yourvitality.data.activity

import androidx.room.Room
import androidx.room.useWriterConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.domain.activity.StepCounterReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The Room daily steps on a real database file, with the framework SQLite driver standing in for the bundled one
 * (whose natives cannot load on the Robolectric host JVM).
 */
@RunWith(RobolectricTestRunner::class)
class RoomDailyStepsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val clock = FixedClock(Instant.parse("2027-01-04T09:00:00Z"))
    private val openDatabases = mutableListOf<YourVitalityDatabase>()
    private val databaseFile: File by lazy { temporaryFolder.root.resolve("your_vitality.db") }

    @After
    fun tearDown() {
        openDatabases.forEach { it.close() }
        stopKoin()
    }

    @Test
    fun readingsAddTheStepsSinceThePreviousOneToTheirDay() =
        runTest {
            val repository = repositoryOn(openDatabase())

            repository.record(reading(10_000), monday)
            repository.record(reading(10_400), monday)
            repository.record(reading(11_000), monday)
            repository.record(reading(11_250), tuesday)

            assertEquals(1_000, repository.stepsOn(monday).first())
            assertEquals(250, repository.stepsOn(tuesday).first())
            assertEquals(0, repository.stepsOn(LocalDate(2027, 1, 6)).first())
        }

    @Test
    fun stepsAndTheLastReadingSurviveClosingAndReopeningTheDatabaseFile() =
        runTest {
            val writingDatabase = openDatabase()
            val writer = repositoryOn(writingDatabase)
            writer.record(reading(10_000), monday)
            writer.record(reading(10_500), monday)
            writingDatabase.close()

            val reader = repositoryOn(openDatabase())
            reader.record(reading(10_700), monday)

            assertEquals(700, reader.stepsOn(monday).first())
        }

    @Test
    fun afterARebootTheNewCounterIsCountedWhole() =
        runTest {
            val repository = repositoryOn(openDatabase())
            repository.record(StepCounterReading(counter = 20_000, bootCount = 1), monday)

            repository.record(StepCounterReading(counter = 300, bootCount = 2), monday)

            assertEquals(300, repository.stepsOn(monday).first())
        }

    @Test
    fun clearingTheLastReadingMakesTheNextOneABaseline() =
        runTest {
            val repository = repositoryOn(openDatabase())
            repository.record(reading(1_000), monday)
            repository.record(reading(1_500), monday)

            repository.clearLastReading()
            repository.record(reading(9_000), monday)
            repository.record(reading(9_100), monday)

            assertEquals(600, repository.stepsOn(monday).first())
        }

    @Test
    fun sqliteFailuresAreReportedAsStorageErrors() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            database.useWriterConnection { connection ->
                connection.usePrepared("DROP TABLE daily_steps") { it.step() }
                connection.usePrepared("DROP TABLE step_counter_readings") { it.step() }
            }

            assertNotNull(storageErrorOf { repository.record(reading(1_000), monday) })
            assertNotNull(storageErrorOf { repository.clearLastReading() })
            assertNotNull(storageErrorOf { repository.stepsOn(monday).first() })
        }

    /** Returns the storage error thrown by [block], or `null` if it completed; any other failure propagates. */
    private suspend fun storageErrorOf(block: suspend () -> Unit): IOException? =
        try {
            block()
            null
        } catch (error: IOException) {
            error
        }

    private fun openDatabase(): YourVitalityDatabase =
        Room
            .databaseBuilder<YourVitalityDatabase>(RuntimeEnvironment.getApplication(), databaseFile.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
            .also(openDatabases::add)

    private fun repositoryOn(database: YourVitalityDatabase) = RoomDailyStepsRepository(database.dailyStepsDao(), clock)

    private fun reading(counter: Long) = StepCounterReading(counter = counter, bootCount = 1)

    private class FixedClock(
        private val now: Instant,
    ) : Clock {
        override fun now(): Instant = now
    }

    private companion object {
        val monday = LocalDate(2027, 1, 4)
        val tuesday = LocalDate(2027, 1, 5)
    }
}
