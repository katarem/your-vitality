package com.katarem.yourvitality.reminder

import android.Manifest
import android.app.AlarmManager
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.katarem.yourvitality.MainActivity
import com.katarem.yourvitality.TestYourVitalityApplication
import com.katarem.yourvitality.reminder.ReminderTestSupport.alarms
import com.katarem.yourvitality.reminder.ReminderTestSupport.grantNotificationPermission
import com.katarem.yourvitality.reminder.ReminderTestSupport.onBackgroundThread
import com.katarem.yourvitality.reminder.ReminderTestSupport.reminders
import com.katarem.yourvitality.reminder.ReminderTestSupport.remindersAt18
import com.katarem.yourvitality.reminder.ReminderTestSupport.triggerInstant
import com.katarem.yourvitality.ui.reminder.WorkoutRemindersTags
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.time.Instant

/** The reminders card in the Profile tab, with the real wiring and Robolectric's alarm manager. Monday 10:00 Madrid. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class WorkoutRemindersFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication
    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
        stopKoin()
    }

    @Test
    fun remindersAreOffAt1800ByDefault() {
        openProfile()

        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performScrollTo().assertIsOff()
        composeRule.onNodeWithTag(WorkoutRemindersTags.TIME).assertTextEquals("18:00")
        assertTrue(alarms(application).isEmpty())
    }

    @Test
    fun turningRemindersOnSchedulesOneInexactAlarmForTodayAt1800() {
        grantNotificationPermission(application)
        openProfile()

        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performScrollTo().performClick()

        composeRule.waitUntil(TIMEOUT_MILLIS) { alarms(application).isNotEmpty() }
        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).assertIsOn()
        val alarm = alarms(application).single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
        assertTrue(alarm.isAllowWhileIdle)
        assertEquals(Instant.parse("2027-01-04T17:00:00Z"), alarm.triggerInstant())
    }

    @Test
    fun turningRemindersOffRemovesTheAlarm() {
        grantNotificationPermission(application)
        onBackgroundThread { reminders().update(remindersAt18) }
        openProfile()
        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performScrollTo().assertIsOn()

        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performClick()

        composeRule.waitUntil(TIMEOUT_MILLIS) { alarms(application).isEmpty() }
        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).assertIsOff()
    }

    @Test
    fun changingTheTimeReplacesTheAlarm() {
        onBackgroundThread { reminders().update(remindersAt18) }

        onBackgroundThread { reminders().update(remindersAt18.copy(time = LocalTime(7, 0))) }

        assertEquals(listOf(Instant.parse("2027-01-05T06:00:00Z")), alarms(application).map { it.triggerInstant() })
    }

    @Test
    fun theTimePickerOpensWithTheCurrentTimeAndKeepsItOnConfirm() {
        openProfile()

        composeRule.onNodeWithTag(WorkoutRemindersTags.TIME).performScrollTo().performClick()
        composeRule.onNodeWithTag(WorkoutRemindersTags.TIME_PICKER).assertExists()
        composeRule.onNodeWithTag(WorkoutRemindersTags.TIME_PICKER_CONFIRM).performClick()

        composeRule.onNodeWithTag(WorkoutRemindersTags.TIME_PICKER).assertDoesNotExist()
        composeRule.onNodeWithTag(WorkoutRemindersTags.TIME).assertTextEquals("18:00")
    }

    @Test
    @Config(sdk = [33])
    fun onAndroid13TurningRemindersOnAsksForThePermissionAndADenialKeepsThemOff() {
        openProfile()

        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performScrollTo().performClick()
        answerPermissionRequest(granted = false)

        composeRule.waitUntilExactlyOneExists(hasTestTag(WorkoutRemindersTags.NOTIFICATIONS_BLOCKED))
        composeRule.onNodeWithTag(WorkoutRemindersTags.OPEN_SETTINGS).assertExists()
        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).assertIsOff()
        assertTrue(alarms(application).isEmpty())
    }

    @Test
    @Config(sdk = [33])
    fun onAndroid13GrantingThePermissionTurnsRemindersOn() {
        openProfile()

        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performScrollTo().performClick()
        answerPermissionRequest(granted = true)

        composeRule.waitUntil(TIMEOUT_MILLIS) { alarms(application).isNotEmpty() }
        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).assertIsOn()
        composeRule.onNodeWithTag(WorkoutRemindersTags.NOTIFICATIONS_BLOCKED).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [32])
    fun beforeAndroid13NoPermissionIsAskedFor() {
        openProfile()

        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).performScrollTo().performClick()

        composeRule.waitUntil(TIMEOUT_MILLIS) { alarms(application).isNotEmpty() }
        composeRule.onNodeWithTag(WorkoutRemindersTags.SWITCH).assertIsOn()
        scenario?.onActivity { activity -> assertNull(shadowOf(activity).lastRequestedPermission) }
    }

    private fun openProfile() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(WorkoutRemindersTags.SECTION))
    }

    /** Checks that the system prompt was shown for POST_NOTIFICATIONS and answers it. */
    private fun answerPermissionRequest(granted: Boolean) {
        composeRule.waitForIdle()
        scenario?.onActivity { activity ->
            val request = requireNotNull(shadowOf(activity).lastRequestedPermission) { "No permission was requested" }
            assertEquals(listOf(Manifest.permission.POST_NOTIFICATIONS), request.requestedPermissions.toList())
            if (granted) grantNotificationPermission(application)
            val result = if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
            @Suppress("DEPRECATION")
            activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, intArrayOf(result))
        }
    }

    private companion object {
        /** Saving goes through the DataStore on a background thread, which can take over a second under Robolectric. */
        const val TIMEOUT_MILLIS = 5_000L
    }
}
