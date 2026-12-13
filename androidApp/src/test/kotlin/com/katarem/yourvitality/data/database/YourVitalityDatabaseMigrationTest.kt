package com.katarem.yourvitality.data.database

import androidx.room.Room
import androidx.room.useReaderConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.katarem.yourvitality.data.meal.RoomMealLogRepository
import com.katarem.yourvitality.data.workout.RoomWorkoutPlanRepository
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
 * An install that still has the v1 database (workout plans only) is upgraded to the current version without losing
 * data. The v1 file is built from the committed `1.json`, the single source of truth of that schema; opening it with
 * the current database runs the migration and Room's schema validation, so a wrong migration fails here.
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
            createVersion1DatabaseWithOnePlan()

            val migrated = openCurrentDatabase()

            assertEquals(2L, querySingleLong(migrated, "PRAGMA user_version"))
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
            val id = meals.save(paella)
            assertEquals(listOf(paella.copy(id = id)), meals.entriesOn(monday).first())
        }

    private fun createVersion1DatabaseWithOnePlan() {
        val schema = readSchema(version = 1)
        val connection = AndroidSQLiteDriver().open(databaseFile.absolutePath)
        try {
            schema.creationStatements().forEach(connection::execSQL)
            connection.execSQL("PRAGMA user_version = 1")
            connection.insertFullBodyPlan()
        } finally {
            connection.close()
        }
    }

    /** The plan as the v1 app stored it: active, one Monday with a weighted and a bodyweight exercise. */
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
