package com.katarem.yourvitality.data.meal

import androidx.room.Room
import androidx.room.useWriterConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.IOException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The Room meal log on a real database file, with the framework SQLite driver standing in for the bundled one
 * (whose natives cannot load on the Robolectric host JVM).
 */
@RunWith(RobolectricTestRunner::class)
class RoomMealLogRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val clock = MutableClock(Instant.parse("2027-01-04T09:00:00Z"))
    private val openDatabases = mutableListOf<YourVitalityDatabase>()
    private val databaseFile: File by lazy { temporaryFolder.root.resolve("your_vitality.db") }

    @After
    fun tearDown() {
        openDatabases.forEach { it.close() }
        stopKoin()
    }

    @Test
    fun entriesAreReadBackAfterClosingAndReopeningTheDatabaseFile() =
        runTest {
            val writingDatabase = openDatabase()
            val writer = repositoryOn(writingDatabase)
            val paellaId = writer.add(paella)
            clock.advance()
            val toastId = writer.add(toast.copy(date = monday))
            val written = writer.entriesOn(monday).first()
            writingDatabase.close()

            val reread = repositoryOn(openDatabase()).entriesOn(monday).first()

            assertEquals(written, reread)
            assertEquals(
                listOf(
                    paella.copy(id = paellaId, loggedAt = Instant.parse("2027-01-04T09:00:00Z")),
                    toast.copy(id = toastId, date = monday, loggedAt = Instant.parse("2027-01-04T09:01:00Z")),
                ),
                reread,
            )
        }

    @Test
    fun entriesAreReturnedOnlyForTheirOwnDay() =
        runTest {
            val repository = repositoryOn(openDatabase())
            val mondayId = repository.add(paella)
            val tuesdayId = repository.add(paella.copy(date = tuesday, name = "Salad", kcal = 300))

            assertEquals(listOf(mondayId), repository.entriesOn(monday).first().map { it.id })
            assertEquals(listOf(tuesdayId), repository.entriesOn(tuesday).first().map { it.id })
            assertEquals(emptyList<MealEntry>(), repository.entriesOn(LocalDate(2027, 1, 3)).first())
        }

    @Test
    fun entriesOfADayAreInLoggingOrder() =
        runTest {
            val repository = repositoryOn(openDatabase())
            repository.add(paella.copy(name = "First"))
            clock.advance()
            repository.add(paella.copy(name = "Second", mealType = MealType.BREAKFAST))
            // Same instant as the previous one: the insertion order (id) decides.
            repository.add(paella.copy(name = "Third"))

            assertEquals(listOf("First", "Second", "Third"), repository.entriesOn(monday).first().map { it.name })
        }

    @Test
    fun updatingAnEntryKeepsItsIdAndLoggingInstant() =
        runTest {
            val repository = repositoryOn(openDatabase())
            val id = repository.add(paella)
            val original = repository.entry(id)
            clock.advance()

            val updated = repository.update(paella.copy(id = id, name = "Paella mixta", kcal = 700))

            assertTrue(updated)
            val stored = repository.entry(id)
            assertEquals(original?.copy(name = "Paella mixta", kcal = 700), stored)
            assertEquals(Instant.parse("2027-01-04T09:00:00Z"), stored?.loggedAt)
            assertEquals(1, repository.entriesOn(monday).first().size)
        }

    @Test
    fun updatingAnEntryThatNoLongerExistsReturnsFalseAndStoresNothing() =
        runTest {
            val repository = repositoryOn(openDatabase())
            val id = repository.add(paella)
            repository.delete(id)

            val updated = repository.update(paella.copy(id = id, name = "Paella mixta"))

            assertFalse(updated)
            assertNull(repository.entry(id))
            assertEquals(emptyList<MealEntry>(), repository.entriesOn(monday).first())
        }

    @Test
    fun deleteReturnsWhetherTheEntryExisted() =
        runTest {
            val repository = repositoryOn(openDatabase())
            val id = repository.add(paella)

            assertFalse(repository.delete(UNKNOWN_ID))
            assertEquals(1, repository.entriesOn(monday).first().size)
            assertTrue(repository.delete(id))
            assertEquals(emptyList<MealEntry>(), repository.entriesOn(monday).first())
            assertNull(repository.entry(id))
            assertFalse(repository.delete(id))
        }

    @Test
    fun sqliteFailuresSurfaceAsStorageErrors() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            // Every meal query now fails inside SQLite ("no such table").
            database.useWriterConnection { connection ->
                connection.usePrepared("DROP TABLE meal_entries") { it.step() }
            }

            assertNotNull(storageErrorOf { repository.add(paella) })
            assertNotNull(storageErrorOf { repository.entry(1) })
            assertNotNull(storageErrorOf { repository.delete(1) })
            assertNotNull(storageErrorOf { repository.entriesOn(monday).first() })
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

    private fun repositoryOn(database: YourVitalityDatabase) = RoomMealLogRepository(database.mealEntryDao(), clock)

    private class MutableClock(
        private var now: Instant,
    ) : Clock {
        override fun now(): Instant = now

        fun advance() {
            now += 1.minutes
        }
    }

    private companion object {
        const val UNKNOWN_ID = 999L

        val monday = LocalDate(2027, 1, 4)
        val tuesday = LocalDate(2027, 1, 5)

        // The repository stamps new entries with the clock, so the loggedAt given here is ignored.
        val paella =
            MealEntry(
                id = 0,
                date = monday,
                mealType = MealType.LUNCH,
                name = "Paella",
                kcal = 650,
                loggedAt = Instant.DISTANT_PAST,
            )
        val toast =
            MealEntry(
                id = 0,
                date = LocalDate(2027, 1, 3),
                mealType = MealType.BREAKFAST,
                name = "Toast",
                kcal = 200,
                loggedAt = Instant.DISTANT_PAST,
            )
    }
}
