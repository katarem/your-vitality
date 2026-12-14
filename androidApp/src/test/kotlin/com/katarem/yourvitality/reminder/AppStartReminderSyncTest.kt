package com.katarem.yourvitality.reminder

import android.content.Intent
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.katarem.yourvitality.TestYourVitalityApplication
import com.katarem.yourvitality.data.reminder.DataStoreWorkoutReminderSettingsRepository
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettingsRepository
import com.katarem.yourvitality.reminder.ReminderTestSupport.alarms
import com.katarem.yourvitality.reminder.ReminderTestSupport.awaitCondition
import com.katarem.yourvitality.reminder.ReminderTestSupport.onBackgroundThread
import com.katarem.yourvitality.reminder.ReminderTestSupport.remindersAt18
import com.katarem.yourvitality.reminder.ReminderTestSupport.triggerInstant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * App start with reminders already on at 18:00, at 19:00 on Monday 2027-01-04 in Madrid: the alarm is set again for
 * tomorrow, and today's passed reminder is not delivered at app start, only after a system event such as a boot.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = AppStartReminderSyncTest.RemindersOnApplication::class)
class AppStartReminderSyncTest {
    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun appStartSetsTheAlarmAgainWithoutDeliveringTodaysPassedReminder() {
        awaitCondition { alarms(application).isNotEmpty() }

        assertEquals(listOf(Instant.parse("2027-01-05T17:00:00Z")), alarms(application).map { it.triggerInstant() })
        assertNull(onBackgroundThread { settingsRepository().lastHandledDay() })
    }

    @Test
    fun aBootAfterAppStartDeliversTodaysMissedReminder() {
        awaitCondition { alarms(application).isNotEmpty() }

        application.sendBroadcast(Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(application.packageName))

        awaitCondition { onBackgroundThread { settingsRepository().lastHandledDay() } == LocalDate(2027, 1, 4) }
    }

    private fun settingsRepository(): WorkoutReminderSettingsRepository = GlobalContext.get().get()

    /** Saves reminders on at 18:00 before the app starts, as a previous run of the app would have. */
    class RemindersOnApplication : TestYourVitalityApplication() {
        override fun onCreate() {
            now = Instant.parse("2027-01-04T18:00:00Z")
            val scope = CoroutineScope(Dispatchers.IO + Job())
            runBlocking {
                val dataStore =
                    PreferenceDataStoreFactory.createWithPath(
                        scope = scope,
                    ) { reminderSettingsFile.toOkioPath() }
                DataStoreWorkoutReminderSettingsRepository(dataStore).save(remindersAt18)
                // DataStore allows a single active instance per file; the app opens its own one next.
                scope.coroutineContext.job.cancelAndJoin()
            }
            super.onCreate()
        }
    }
}
