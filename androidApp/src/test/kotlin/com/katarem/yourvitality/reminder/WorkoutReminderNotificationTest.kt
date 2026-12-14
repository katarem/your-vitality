package com.katarem.yourvitality.reminder

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import com.katarem.yourvitality.MainActivity
import com.katarem.yourvitality.TestYourVitalityApplication
import com.katarem.yourvitality.data.reminder.AndroidReminderNotifier
import com.katarem.yourvitality.data.reminder.ReminderIntents
import com.katarem.yourvitality.reminder.ReminderTestSupport.alarms
import com.katarem.yourvitality.reminder.ReminderTestSupport.awaitCondition
import com.katarem.yourvitality.reminder.ReminderTestSupport.fullBody
import com.katarem.yourvitality.reminder.ReminderTestSupport.grantNotificationPermission
import com.katarem.yourvitality.reminder.ReminderTestSupport.legs
import com.katarem.yourvitality.reminder.ReminderTestSupport.notifications
import com.katarem.yourvitality.reminder.ReminderTestSupport.onBackgroundThread
import com.katarem.yourvitality.reminder.ReminderTestSupport.plans
import com.katarem.yourvitality.reminder.ReminderTestSupport.reminders
import com.katarem.yourvitality.reminder.ReminderTestSupport.remindersAt18
import com.katarem.yourvitality.reminder.ReminderTestSupport.triggerInstant
import com.katarem.yourvitality.ui.reminder.WorkoutRemindersTags
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * What happens when the reminder alarm fires: the notification, the next alarm and tapping the notification. The
 * plan "Full body" trains on Monday 2027-01-04 (3 exercises); reminders are on at 18:00 Madrid (17:00 UTC).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class WorkoutReminderNotificationTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication
    private var scenario: ActivityScenario<MainActivity>? = null
    private var activityController: ActivityController<MainActivity>? = null

    @Before
    fun setUp() {
        grantNotificationPermission(application)
        onBackgroundThread {
            plans().save(fullBody)
            reminders().update(remindersAt18)
        }
    }

    @After
    fun tearDown() {
        scenario?.close()
        activityController?.pause()?.stop()?.destroy()
        stopKoin()
    }

    @Test
    fun onATrainingDayTheReminderNamesThePlanAndTodaysExercises() {
        fireReminderAt("2027-01-04T17:00:00Z")

        val notification = notifications(application).single()
        assertEquals("Time to train: Full body", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("3 exercises today", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(AndroidReminderNotifier.CHANNEL_ID, notification.channelId)
        val channel =
            application
                .getSystemService(
                    NotificationManager::class.java,
                ).getNotificationChannel(notification.channelId)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        assertEquals("Workout reminders", channel.name)
        assertEquals(listOf(Instant.parse("2027-01-05T17:00:00Z")), alarms(application).map { it.triggerInstant() })
    }

    @Test
    @Config(qualifiers = "es")
    fun theReminderIsInTheDeviceLanguage() {
        fireReminderAt("2027-01-04T17:00:00Z")

        val notification = notifications(application).single()
        assertEquals("Hora de entrenar: Full body", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("3 ejercicios hoy", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test
    fun onARestDayNothingIsShownAndTheNextReminderIsScheduled() {
        fireReminderAt("2027-01-05T17:00:00Z")

        assertTrue(notifications(application).isEmpty())
        assertEquals(listOf(Instant.parse("2027-01-06T17:00:00Z")), alarms(application).map { it.triggerInstant() })
    }

    @Test
    fun withNotificationsBlockedNothingIsShown() {
        shadowOf(application.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)

        fireReminderAt("2027-01-04T17:00:00Z")

        assertTrue(notifications(application).isEmpty())
        assertEquals(listOf(Instant.parse("2027-01-05T17:00:00Z")), alarms(application).map { it.triggerInstant() })
    }

    @Test
    fun theReminderFollowsTheActivePlanChosenAfterTurningRemindersOn() {
        onBackgroundThread {
            val legsId = plans().save(legs)
            plans().setActive(legsId)
        }

        fireReminderAt("2027-01-05T17:00:00Z")

        val notification = notifications(application).single()
        assertEquals("Time to train: Legs", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("1 exercise today", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test
    fun tappingTheReminderOpensTheAppWithAnImmutableIntent() {
        fireReminderAt("2027-01-04T17:00:00Z")

        val tap = shadowOf(notifications(application).single().contentIntent)
        assertTrue(tap.isActivity)
        assertTrue(tap.isImmutable)
        assertEquals(MainActivity::class.java.name, tap.savedIntent.component?.className)
        assertEquals(ReminderIntents.ACTION_OPEN_HOME, tap.savedIntent.action)
    }

    @Test
    fun tappingTheReminderFromAColdStartShowsHome() {
        fireReminderAt("2027-01-04T17:00:00Z")
        val tapIntent = shadowOf(notifications(application).single().contentIntent).savedIntent

        // Same target and action without the task flags, which ActivityScenario cannot track (close() never returns).
        scenario = ActivityScenario.launch(Intent(tapIntent.action).setComponent(tapIntent.component))

        composeRule.waitUntilExactlyOneExists(hasText("Ready to train today?"))
    }

    @Test
    fun tappingTheReminderWhileTheAppIsOnAnotherTabShowsHome() {
        fireReminderAt("2027-01-04T17:00:00Z")
        val tapIntent = shadowOf(notifications(application).single().contentIntent).savedIntent
        // A controller rather than ActivityScenario: newIntent pauses the activity, delivers the intent and resumes
        // it, as the system does for a single-top launch.
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup().also { activityController = it }
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(WorkoutRemindersTags.SECTION))

        controller.newIntent(tapIntent)

        composeRule.waitUntilExactlyOneExists(hasText("Ready to train today?"))
        composeRule.onNodeWithTag("nav_home").assertIsSelected()
    }

    /** Moves the clock to [instant], fires the pending reminder alarm and waits until the next one is scheduled. */
    private fun fireReminderAt(instant: String) {
        application.now = Instant.parse(instant)
        val alarmManager = shadowOf(application.getSystemService(AlarmManager::class.java))
        val alarm = alarmManager.scheduledAlarms.single()
        alarmManager.fireAlarm(alarm)
        awaitCondition { alarmManager.scheduledAlarms.any { it.triggerAtMs > alarm.triggerAtMs } }
    }
}
