package com.katarem.yourvitality.data.database

import androidx.room.Room
import androidx.room.useReaderConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.katarem.yourvitality.data.activity.RoomDailyStepsRepository
import com.katarem.yourvitality.data.meal.RoomMealLogRepository
import com.katarem.yourvitality.data.workout.RoomWorkoutCompletionRepository
import com.katarem.yourvitality.data.workout.RoomWorkoutPlanRepository
import com.katarem.yourvitality.domain.activity.StepCounterReading
import com.katarem.yourvitality.domain.meal.MealEntry
import com.katarem.yourvitality.domain.meal.MealType
import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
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
 * An install that still has an older database (v1: workout plans only; v2: plans and the meal log; v3: plus the
 * workout completions) is upgraded to the current version without losing data. Each old file is built from its
 * committed `<version>.json`, the single source of truth of that schema; opening it with the current database runs
 * the migrations and Room's schema validation, so a wrong migration fails here.
 */
@RunWith(RobolectricTestRunner::class)
class YourVitalityDatabaseMigrationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val clock = FixedClock(Instant.parse("2027-01-04T09:00:00Z"))
    private val databaseFile: File by lazy { temporaryFolder.root.resolve("your_vitality.db") }
    private var database: YourVitalityDatabase? = null

    @After
    fun tearDown() {
        database?.close()
        stopKoin()
    }

    @Test
    fun upgradingFromVersion1KeepsEveryWorkoutPlanAndAddsTheMealLog() =
        runTest {
            createOldDatabase(version = 1) { insertFullBodyPlan() }

            val migrated = openCurrentDatabase()

            assertEquals(CURRENT_VERSION, querySingleLong(migrated, "PRAGMA user_version"))
            assertEquals(
                WorkoutPlans(plans = listOf(fullBody), activePlanId = fullBody.id),
                RoomWorkoutPlanRepository(migrated.workoutPlanDao(), clock).plans.first(),
            )
            val meals = RoomMealLogRepository(migrated.mealEntryDao(), clock)
            val monday = LocalDate(2027, 1, 4)
            val paella =
                MealEntry(
                    id = 0,
                    date = monday,
                    mealType = MealType.LUNCH,
                    name = "Paella",
                    kcal = 650,
                    loggedAt = clock.now(),
                )
            val id = meals.add(paella)
            assertEquals(listOf(paella.copy(id = id)), meals.entriesOn(monday).first())
        }

    @Test
    fun upgradingFromVersion2KeepsPlansAndMealsAndAddsTheWorkoutCompletions() =
        runTest {
            createOldDatabase(version = 2) {
                insertFullBodyPlan()
                execSQL(
                    "INSERT INTO meal_entries (id, local_date, meal_type, name, kcal, logged_at_epoch_ms) " +
                        "VALUES (1, '2027-01-04', 'LUNCH', 'Paella', 650, 1798966800000)",
                )
            }

            val migrated = openCurrentDatabase()

            assertEquals(CURRENT_VERSION, querySingleLong(migrated, "PRAGMA user_version"))
            assertEquals(
                WorkoutPlans(plans = listOf(fullBody), activePlanId = fullBody.id),
                RoomWorkoutPlanRepository(migrated.workoutPlanDao(), clock).plans.first(),
            )
            val monday = LocalDate(2027, 1, 4)
            assertEquals(
                listOf(
                    MealEntry(
                        id = 1,
                        date = monday,
                        mealType = MealType.LUNCH,
                        name = "Paella",
                        kcal = 650,
                        loggedAt = Instant.fromEpochMilliseconds(1798966800000),
                    ),
                ),
                RoomMealLogRepository(migrated.mealEntryDao(), clock).entriesOn(monday).first(),
            )
            val completions = RoomWorkoutCompletionRepository(migrated.workoutCompletionDao(), clock)
            assertEquals(emptySet<LocalDate>(), completions.completedDates.first())
            completions.markCompleted(monday)
            assertEquals(setOf(monday), completions.completedDates.first())
        }

    @Test
    fun upgradingFromVersion3KeepsPlansMealsAndCompletionsAndAddsTheDailySteps() =
        runTest {
            createOldDatabase(version = 3) {
                insertFullBodyPlan()
                execSQL(
                    "INSERT INTO meal_entries (id, local_date, meal_type, name, kcal, logged_at_epoch_ms) " +
                        "VALUES (1, '2027-01-04', 'LUNCH', 'Paella', 650, 1798966800000)",
                )
                execSQL(
                    "INSERT INTO workout_completions (local_date, completed_at_epoch_ms) " +
                        "VALUES ('2027-01-04', 1798966800000)",
                )
            }

            val migrated = openCurrentDatabase()

            assertEquals(CURRENT_VERSION, querySingleLong(migrated, "PRAGMA user_version"))
            assertEquals(
                WorkoutPlans(plans = listOf(fullBody), activePlanId = fullBody.id),
                RoomWorkoutPlanRepository(migrated.workoutPlanDao(), clock).plans.first(),
            )
            val monday = LocalDate(2027, 1, 4)
            assertEquals(
                listOf("Paella"),
                RoomMealLogRepository(migrated.mealEntryDao(), clock).entriesOn(monday).first().map { it.name },
            )
            assertEquals(
                setOf(monday),
                RoomWorkoutCompletionRepository(migrated.workoutCompletionDao(), clock).completedDates.first(),
            )
            val steps = RoomDailyStepsRepository(migrated.dailyStepsDao(), clock)
            assertEquals(0, steps.stepsOn(monday).first())
            steps.record(StepCounterReading(counter = 1_000, bootCount = 1), monday)
            steps.record(StepCounterReading(counter = 1_800, bootCount = 1), monday)
            assertEquals(800, steps.stepsOn(monday).first())
        }

    /** Creates the database file exactly as the app at [version] did, then lets [insertData] fill it. */
    private fun createOldDatabase(
        version: Int,
        insertData: SQLiteConnection.() -> Unit,
    ) {
        val schema = readSchema(version)
        val connection = AndroidSQLiteDriver().open(databaseFile.absolutePath)
        try {
            schema.creationStatements().forEach(connection::execSQL)
            connection.execSQL("PRAGMA user_version = $version")
            connection.insertData()
        } finally {
            connection.close()
        }
    }

    /** The plan as the v1 and v2 apps stored it: active, one Monday with a weighted and a bodyweight exercise. */
    private fun SQLiteConnection.insertFullBodyPlan() {
        execSQL(
            "INSERT INTO workout_plans (id, name, is_active, created_at_epoch_ms, updated_at_epoch_ms) " +
                "VALUES (1, 'Full body', 1, 1798966800000, 1798966800000)",
        )
        execSQL("INSERT INTO training_days (id, plan_id, iso_day_of_week) VALUES (1, 1, 1)")
        execSQL(
            "INSERT INTO exercises (id, training_day_id, position, name, sets, reps, weight_kg) VALUES " +
                "(1, 1, 0, 'Squat', 4, 8, 62.5), (2, 1, 1, 'Push-up', 3, 15, NULL)",
        )
    }

    private fun openCurrentDatabase(): YourVitalityDatabase =
        Room
            .databaseBuilder<YourVitalityDatabase>(RuntimeEnvironment.getApplication(), databaseFile.absolutePath)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
            .also { database = it }

    private fun readSchema(version: Int): JsonObject {
        val schemaDirectory =
            requireNotNull(System.getProperty("room.schemaDirectory")) {
                "The room.schemaDirectory system property is set by androidApp/build.gradle.kts"
            }
        val file = File(schemaDirectory, "${YourVitalityDatabase::class.qualifiedName}/$version.json")
        return Json
            .parseToJsonElement(file.readText())
            .jsonObject
            .getValue("database")
            .jsonObject
    }

    /** Tables with their indices, then Room's own setup queries (master table and identity hash). */
    private fun JsonObject.creationStatements(): List<String> {
        val tableStatements =
            getValue("entities").jsonArray.flatMap { entity ->
                val table = entity.jsonObject
                val tableName = table.getValue("tableName").jsonPrimitive.content
                val indices = table["indices"]?.jsonArray.orEmpty().map { it.jsonObject.getValue("createSql") }
                (listOf(table.getValue("createSql")) + indices).map {
                    it.jsonPrimitive.content.replace("\${TABLE_NAME}", tableName)
                }
            }
        return tableStatements + getValue("setupQueries").jsonArray.map { it.jsonPrimitive.content }
    }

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

    private class FixedClock(
        private val now: Instant,
    ) : Clock {
        override fun now(): Instant = now
    }

    private companion object {
        const val CURRENT_VERSION = 4L

        val fullBody =
            WorkoutPlan(
                id = 1,
                name = "Full body",
                days =
                    listOf(
                        TrainingDay(
                            DayOfWeek.MONDAY,
                            listOf(
                                Exercise("Squat", 4, 8, ExerciseLoad.Weighted(62.5)),
                                Exercise("Push-up", 3, 15, ExerciseLoad.Bodyweight),
                            ),
                        ),
                    ),
            )
    }
}
