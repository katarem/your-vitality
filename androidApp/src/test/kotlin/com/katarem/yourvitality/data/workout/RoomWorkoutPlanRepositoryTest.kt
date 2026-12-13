package com.katarem.yourvitality.data.workout

import androidx.room.Room
import androidx.room.useReaderConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.katarem.yourvitality.data.database.YourVitalityDatabase
import com.katarem.yourvitality.domain.workout.DeletePlanResult
import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The Room repository on a real database file. The framework SQLite driver stands in for the bundled one,
 * whose natives cannot load on the Robolectric host JVM; the schema, DAO and transactions are the same.
 */
@RunWith(RobolectricTestRunner::class)
class RoomWorkoutPlanRepositoryTest {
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
    fun plansAreReadBackAfterClosingAndReopeningTheDatabaseFile() =
        runTest {
            val writingDatabase = openDatabase()
            val writer = repositoryOn(writingDatabase)
            val fullBodyId = writer.save(fullBody)
            val upperBodyId = writer.save(upperBody)
            writer.setActive(upperBodyId)
            val written = writer.plans.first()
            writingDatabase.close()

            val reread = repositoryOn(openDatabase()).plans.first()

            assertEquals(written, reread)
            assertEquals(
                WorkoutPlans(
                    plans = listOf(fullBody.copy(id = fullBodyId), upperBody.copy(id = upperBodyId)),
                    activePlanId = upperBodyId,
                ),
                reread,
            )
        }

    @Test
    fun exercisesKeepTheOrderTheyWereAddedInAndTheirLoad() =
        runTest {
            val repository = repositoryOn(openDatabase())

            val id = repository.save(fullBody)

            val monday =
                repository.plans
                    .first()
                    .plans
                    .single { it.id == id }
                    .days
                    .first()
            assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
            assertEquals(listOf("Squat", "Bench press", "Push-up"), monday.exercises.map { it.name })
            assertEquals(
                listOf(ExerciseLoad.Weighted(62.5), ExerciseLoad.Weighted(40.0), ExerciseLoad.Bodyweight),
                monday.exercises.map { it.load },
            )
        }

    @Test
    fun firstSavedPlanBecomesActiveAndLaterPlansDoNot() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)

            val firstId = repository.save(fullBody)
            assertEquals(firstId, repository.plans.first().activePlanId)
            repository.save(upperBody)

            assertEquals(firstId, repository.plans.first().activePlanId)
            assertExactlyOneActivePlan(database)
        }

    @Test
    fun noPlanIsActiveBeforeAnyPlanIsSaved() =
        runTest {
            val repository = repositoryOn(openDatabase())

            assertEquals(WorkoutPlans(plans = emptyList(), activePlanId = null), repository.plans.first())
        }

    @Test
    fun setActiveSwitchesTheActivePlanAndIgnoresUnknownIds() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            repository.save(fullBody)
            val upperBodyId = repository.save(upperBody)

            repository.setActive(upperBodyId)
            assertEquals(upperBodyId, repository.plans.first().activePlanId)
            assertExactlyOneActivePlan(database)

            repository.setActive(UNKNOWN_PLAN_ID)
            assertEquals(upperBodyId, repository.plans.first().activePlanId)
            assertExactlyOneActivePlan(database)
        }

    @Test
    fun editingAPlanReplacesItsDaysAndExercisesAndKeepsItsIdAndActiveStatus() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val fullBodyId = repository.save(fullBody)
            val upperBodyId = repository.save(upperBody)
            val edited =
                WorkoutPlan(
                    id = fullBodyId,
                    name = "Legs",
                    days =
                        listOf(
                            TrainingDay(DayOfWeek.FRIDAY, listOf(Exercise("Lunge", 3, 12, ExerciseLoad.Bodyweight))),
                        ),
                )

            repository.save(edited)

            val plans = repository.plans.first()
            assertEquals(listOf(edited, upperBody.copy(id = upperBodyId)), plans.plans)
            assertEquals(fullBodyId, plans.activePlanId)
            assertExactlyOneActivePlan(database)
            // Edited plan: 1 day / 1 exercise; untouched upper body: 1 day / 1 exercise.
            assertEquals(2L, countRows(database, "training_days"))
            assertEquals(2L, countRows(database, "exercises"))
        }

    @Test
    fun deletingTheActivePlanActivatesTheMostRecentlyUpdatedRemainingPlan() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val firstId = repository.save(fullBody)
            clock.advance()
            repository.save(upperBody)
            clock.advance()
            val thirdId = repository.save(legs)
            repository.setActive(thirdId)
            clock.advance()
            // The first plan is now the most recently updated one, although the second has a higher id.
            repository.save(fullBody.copy(id = firstId, name = "Full body v2"))

            val result = repository.delete(thirdId)

            assertEquals(DeletePlanResult.DELETED, result)
            assertEquals(firstId, repository.plans.first().activePlanId)
            assertExactlyOneActivePlan(database)
        }

    @Test
    fun deletingTheActivePlanActivatesTheHighestRemainingIdWhenUpdateTimesAreEqual() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val firstId = repository.save(fullBody)
            repository.save(upperBody)
            val thirdId = repository.save(legs)

            repository.delete(firstId)

            assertEquals(thirdId, repository.plans.first().activePlanId)
            assertExactlyOneActivePlan(database)
        }

    @Test
    fun deletingANonActivePlanKeepsTheActivePlan() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val firstId = repository.save(fullBody)
            clock.advance()
            val secondId = repository.save(upperBody)

            val result = repository.delete(secondId)

            assertEquals(DeletePlanResult.DELETED, result)
            assertEquals(
                WorkoutPlans(listOf(fullBody.copy(id = firstId)), activePlanId = firstId),
                repository.plans.first(),
            )
            assertExactlyOneActivePlan(database)
        }

    @Test
    fun deletingTheLastPlanIsRefusedAndKeepsIt() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val id = repository.save(fullBody)

            val result = repository.delete(id)

            assertEquals(DeletePlanResult.LAST_PLAN, result)
            assertEquals(WorkoutPlans(listOf(fullBody.copy(id = id)), activePlanId = id), repository.plans.first())
            assertExactlyOneActivePlan(database)
            assertEquals(1L, countRows(database, "training_days"))
            assertEquals(3L, countRows(database, "exercises"))
        }

    @Test
    fun deletingAnUnknownPlanReturnsNotFoundAndChangesNothing() =
        runTest {
            val repository = repositoryOn(openDatabase())
            repository.save(fullBody)
            repository.save(upperBody)
            val before = repository.plans.first()

            val result = repository.delete(UNKNOWN_PLAN_ID)

            assertEquals(DeletePlanResult.NOT_FOUND, result)
            assertEquals(before, repository.plans.first())
        }

    @Test
    fun deletingAPlanRemovesItsDaysAndExercises() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val fullBodyId = repository.save(fullBody)
            repository.save(upperBody)

            repository.delete(fullBodyId)

            assertEquals(1L, countRows(database, "workout_plans"))
            assertEquals(1L, countRows(database, "training_days"))
            assertEquals(1L, countRows(database, "exercises"))
            assertEquals(0L, countOrphanRows(database))
        }

    @Test
    fun savingAPlanThatNoLongerExistsFailsAsStorageErrorAndWritesNothing() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            val id = repository.save(fullBody)
            val before = repository.plans.first()

            val error = storageErrorOf { repository.save(upperBody.copy(id = UNKNOWN_PLAN_ID)) }

            assertNotNull("Expected a storage error", error)
            assertEquals(before, repository.plans.first())
            assertEquals(id, before.activePlanId)
            assertEquals(1L, countRows(database, "training_days"))
            assertEquals(3L, countRows(database, "exercises"))
        }

    @Test
    fun aFailingSaveIsRolledBackAsAWholeAndReportedAsStorageError() =
        runTest {
            val database = openDatabase()
            val repository = repositoryOn(database)
            // Two entries for the same weekday break the unique (plan_id, iso_day_of_week) index midway.
            val duplicatedDay =
                WorkoutPlan(
                    id = 0,
                    name = "Broken",
                    days =
                        listOf(
                            TrainingDay(DayOfWeek.MONDAY, listOf(Exercise("Squat", 4, 8, ExerciseLoad.Weighted(60.0)))),
                            TrainingDay(DayOfWeek.MONDAY, listOf(Exercise("Push-up", 3, 15, ExerciseLoad.Bodyweight))),
                        ),
                )

            val error = storageErrorOf { repository.save(duplicatedDay) }

            assertNotNull("Expected a storage error", error)
            assertEquals(WorkoutPlans(plans = emptyList(), activePlanId = null), repository.plans.first())
            assertEquals(0L, countRows(database, "workout_plans"))
            assertEquals(0L, countRows(database, "training_days"))
            assertEquals(0L, countRows(database, "exercises"))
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
        RoomWorkoutPlanRepository(database.workoutPlanDao(), clock)

    private suspend fun assertExactlyOneActivePlan(database: YourVitalityDatabase) {
        assertEquals(1L, querySingleLong(database, "SELECT COUNT(*) FROM workout_plans WHERE is_active = 1"))
    }

    private suspend fun countRows(
        database: YourVitalityDatabase,
        table: String,
    ): Long = querySingleLong(database, "SELECT COUNT(*) FROM $table")

    private suspend fun countOrphanRows(database: YourVitalityDatabase): Long =
        querySingleLong(
            database,
            "SELECT (SELECT COUNT(*) FROM training_days WHERE plan_id NOT IN (SELECT id FROM workout_plans)) + " +
                "(SELECT COUNT(*) FROM exercises WHERE training_day_id NOT IN (SELECT id FROM training_days))",
        )

    private suspend fun querySingleLong(
        database: YourVitalityDatabase,
        sql: String,
    ): Long =
        database.useReaderConnection { connection ->
            connection.usePrepared(sql) { statement ->
                check(statement.step()) { "No result for $sql" }
                statement.getLong(0)
            }
        }

    private class MutableClock(
        private var now: Instant,
    ) : Clock {
        override fun now(): Instant = now

        fun advance() {
            now += 1.minutes
        }
    }

    private companion object {
        const val UNKNOWN_PLAN_ID = 999L

        val fullBody =
            WorkoutPlan(
                id = 0,
                name = "Full body",
                days =
                    listOf(
                        TrainingDay(
                            DayOfWeek.MONDAY,
                            listOf(
                                // Not alphabetical, so a missing position sort would show.
                                Exercise("Squat", 4, 8, ExerciseLoad.Weighted(62.5)),
                                Exercise("Bench press", 4, 8, ExerciseLoad.Weighted(40.0)),
                                Exercise("Push-up", 3, 15, ExerciseLoad.Bodyweight),
                            ),
                        ),
                    ),
            )

        val upperBody =
            WorkoutPlan(
                id = 0,
                name = "Upper body",
                days =
                    listOf(
                        TrainingDay(DayOfWeek.WEDNESDAY, listOf(Exercise("Pull-up", 3, 6, ExerciseLoad.Bodyweight))),
                    ),
            )

        val legs =
            WorkoutPlan(
                id = 0,
                name = "Legs",
                days =
                    listOf(
                        TrainingDay(
                            DayOfWeek.TUESDAY,
                            listOf(Exercise("Deadlift", 5, 5, ExerciseLoad.Weighted(100.0))),
                        ),
                        TrainingDay(DayOfWeek.SATURDAY, listOf(Exercise("Lunge", 3, 12, ExerciseLoad.Bodyweight))),
                    ),
            )
    }
}
