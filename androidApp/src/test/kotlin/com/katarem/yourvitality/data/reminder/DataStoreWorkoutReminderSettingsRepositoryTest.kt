package com.katarem.yourvitality.data.reminder

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DataStoreWorkoutReminderSettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val openScopes = mutableListOf<CoroutineScope>()

    private val settingsFile: File by lazy { temporaryFolder.root.resolve("reminder_settings.preferences_pb") }

    @After
    fun tearDown() =
        runTest {
            openScopes.forEach { it.coroutineContext.job.cancelAndJoin() }
            stopKoin()
        }

    @Test
    fun remindersAreOffAt1800BeforeAnythingIsSaved() =
        runTest {
            val repository = DataStoreWorkoutReminderSettingsRepository(dataStoreOn(settingsFile, newDataStoreScope()))

            assertEquals(WorkoutReminderSettings(enabled = false, time = LocalTime(18, 0)), repository.settings.first())
            assertNull(repository.lastHandledDay())
        }

    @Test
    fun savedSettingsAndLastHandledDayAreReadBackByAnotherInstanceOnTheSameFile() =
        runTest {
            val saved = WorkoutReminderSettings(enabled = true, time = LocalTime(7, 15))
            val writingScope = newDataStoreScope()
            DataStoreWorkoutReminderSettingsRepository(dataStoreOn(settingsFile, writingScope)).apply {
                save(saved)
                saveLastHandledDay(LocalDate(2027, 1, 4))
            }
            // DataStore allows a single active instance per file, so the writer is closed before reopening.
            writingScope.coroutineContext.job.cancelAndJoin()

            val reread = DataStoreWorkoutReminderSettingsRepository(dataStoreOn(settingsFile, newDataStoreScope()))

            assertEquals(saved, reread.settings.first())
            assertEquals(LocalDate(2027, 1, 4), reread.lastHandledDay())
        }

    @Test
    fun anOutOfRangeTimeFallsBackToTheDefaultTime() =
        runTest {
            val dataStore = dataStoreOn(settingsFile, newDataStoreScope())
            dataStore.edit { it[intPreferencesKey("reminder_minute_of_day")] = 9_999 }

            val settings = DataStoreWorkoutReminderSettingsRepository(dataStore).settings.first()

            assertEquals(LocalTime(18, 0), settings.time)
        }

    private fun newDataStoreScope(): CoroutineScope = CoroutineScope(Dispatchers.IO + Job()).also(openScopes::add)

    private fun dataStoreOn(
        file: File,
        scope: CoroutineScope,
    ) = PreferenceDataStoreFactory.createWithPath(scope = scope) { file.toOkioPath() }
}
