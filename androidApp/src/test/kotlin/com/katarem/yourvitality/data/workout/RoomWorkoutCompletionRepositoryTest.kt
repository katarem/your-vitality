package com.katarem.yourvitality.data.workout

import androidx.room.Room
import androidx.room.useWriterConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.katarem.yourvitality.data.database.YourVitalityDatabase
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
 * The Room workout completions on a real database file, with the framework SQLite driver standing in for the bundled
 * one (whose natives cannot load on the Robolectric host JVM).
 */
@RunWith(RobolectricTestRunner::class)
class RoomWorkoutCompletionRepositoryTest {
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
    fun completionsAreReadBackAfterClosingAndReopeningTheDatabaseFile() =
        runTest {
            val writingDatabase = openDatabase()
            val writer = repositoryOn(writingDatabase)
            writer.markCompleted(monday)
            writer.markCompleted(tuesday)
            writingDatabase.close()

            assertEquals(setOf(monday, tuesday), repositoryOn(openDatabase()).completedDates.first())
        }

    @Test
    fun markingTheSameDayTwiceKeepsOneCompletion() =
        runTest {
            val repository = repositoryOn(openDatabase())

            repository.markCompleted(monday)
            repository.markCompleted(monday)

            assertEquals(setOf(monday), repository.completedDates.first())
        }

    @Test
    fun unmarkingForgetsOnlyThatDay() =
        runTest {
            val repository = repositoryOn(openDatabase())
            repository.markCompleted(monday)
            repository.markCompleted(tuesday)

            repository.unmarkCompleted(monday)
            repository.unmarkCompleted(LocalDate(2027, 1, 6))

            assertEquals(setOf(tuesday), repository.completedDates.first())
        }

    @Test
    fun sqliteFailuresAreReportedAsStorageErrors() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            database.useWriterConnection { connection ->
                connection.usePrepared("DROP TABLE workout_completions") { it.step() }
            }

            assertNotNull(storageErrorOf { repository.markCompleted(monday) })
            assertNotNull(storageErrorOf { repository.unmarkCompleted(monday) })
            assertNotNull(storageErrorOf { repository.completedDates.first() })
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

    private fun repositoryOn(database: YourVitalityDatabase) =
        RoomWorkoutCompletionRepository(database.workoutCompletionDao(), clock)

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
