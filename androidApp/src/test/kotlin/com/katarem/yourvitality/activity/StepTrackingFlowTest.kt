package com.katarem.yourvitality.activity

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Looper
import android.provider.Settings
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import com.katarem.yourvitality.MainActivity
import com.katarem.yourvitality.TestYourVitalityApplication
import com.katarem.yourvitality.data.activity.StepIntents
import com.katarem.yourvitality.data.activity.StepReadingReceiver
import com.katarem.yourvitality.domain.activity.DailyStepsRepository
import com.katarem.yourvitality.domain.activity.StepTracking
import com.katarem.yourvitality.domain.activity.StepTrackingSettings
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile
import com.katarem.yourvitality.domain.profile.UserProfileRepository
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.reminder.ReminderTestSupport.alarms
import com.katarem.yourvitality.reminder.ReminderTestSupport.awaitCondition
import com.katarem.yourvitality.reminder.ReminderTestSupport.onBackgroundThread
import com.katarem.yourvitality.reminder.ReminderTestSupport.triggerInstant
import com.katarem.yourvitality.ui.activity.StepTrackingTags
import com.katarem.yourvitality.ui.home.HomeTags
import com.katarem.yourvitality.ui.meal.MealTags
import com.katarem.yourvitality.ui.profile.ProfileTags
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor
import kotlin.time.Instant

/**
 * Step counting with the real app wiring, Robolectric's sensor manager standing in for the phone's step counter and
 * its alarm manager. Monday 2027-01-04 10:00 in Madrid.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class StepTrackingFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication
    private val sensorManager = application.getSystemService(SensorManager::class.java)
    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
        stopKoin()
    }

    @Test
    fun countingIsOffByDefaultAndHomeHasNoStepsCard() {
        addStepCounter()
        openProfile()

        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).performScrollTo().assertIsOff()
        composeRule.onNodeWithTag(StepTrackingTags.GOAL).assertTextEquals("Daily step goal", "8000")
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.onNodeWithTag(HomeTags.TODAYS_STEPS).assertDoesNotExist()
    }

    @Test
    fun turningCountingOnShowsTheStepsWalkedAfterwardsOnHomeAgainstTheGoal() {
        addStepCounter()
        grantActivityRecognition()
        openProfile()

        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).performScrollTo().performClick()
        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).assertIsOn()
        awaitCondition { onBackgroundThread { stepTracking().status.first().isActive } }
        // The first value is the baseline; only the steps after it are today's.
        sendStepCounter(12_000f)
        sendStepCounter(12_640f)
        awaitCondition { onBackgroundThread { stepsOn(monday) } == 640 }

        composeRule.onNodeWithTag("nav_home").performClick()

        composeRule.waitUntilExactlyOneExists(hasTestTag(HomeTags.STEPS_PROGRESS))
        composeRule.onNodeWithTag(HomeTags.STEPS_PROGRESS).assertTextEquals("640 / 8000 steps")
    }

    @Test
    fun aSavedGoalIsShownOnHome() {
        addStepCounter()
        grantActivityRecognition()
        onBackgroundThread { stepTracking().update(StepTrackingSettings(enabled = true, dailyGoal = 8_000)) }
        openProfile()

        composeRule.onNodeWithTag(StepTrackingTags.GOAL).performScrollTo().performTextReplacement("12000")
        composeRule.onNodeWithTag(StepTrackingTags.SAVE_GOAL).performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(StepTrackingTags.GOAL_SAVED))
        composeRule.onNodeWithTag("nav_home").performClick()

        composeRule.waitUntilExactlyOneExists(hasText("0 / 12000 steps"))
    }

    @Test
    fun whileCountingTheCalorieTargetAddsTheDaysActivityAndTheProfileSaysTheLevelIsNotUsed() {
        addStepCounter()
        grantActivityRecognition()
        onBackgroundThread {
            profiles().save(moderateWoman)
            stepTracking().update(StepTrackingSettings(enabled = true, dailyGoal = 8_000))
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        sendStepCounter(1_000f)
        sendStepCounter(11_000f)
        awaitCondition { onBackgroundThread { stepsOn(monday) } == 10_000 }

        // Sedentary 1542 instead of moderate 1992, plus 10000 steps (204 kcal).
        composeRule.waitUntilExactlyOneExists(hasText("Base 1542 + activity 204 kcal · 10000 steps"))
        composeRule.onNodeWithTag(MealTags.TARGET).assertTextEquals("1746 kcal")

        composeRule.onNodeWithTag("nav_meals").performClick()
        composeRule.waitUntilExactlyOneExists(hasText("Base 1542 + activity 204 kcal · 10000 steps"))

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(ProfileTags.ACTIVITY_MEASURED_NOTICE))
        composeRule.onNodeWithTag(ProfileTags.TARGET).performScrollTo().assertTextEquals("1542 kcal/day")
    }

    @Test
    fun turningCountingOnSchedulesTheDailyReadingAt2350AndOffRemovesIt() {
        addStepCounter()
        grantActivityRecognition()

        onBackgroundThread { stepTracking().update(StepTrackingSettings(enabled = true, dailyGoal = 8_000)) }

        val alarm = alarms(application).single()
        assertEquals(AlarmManager.RTC_WAKEUP, alarm.getType())
        assertTrue(alarm.isAllowWhileIdle)
        assertEquals(Instant.parse("2027-01-04T22:50:00Z"), alarm.triggerInstant())
        // The alarm carries the instant it is due, so a late delivery still credits that day.
        val alarmIntent = shadowOf(alarm.operation).savedIntent
        assertEquals(StepIntents.ACTION_STEP_READING_DUE, alarmIntent.action)
        assertEquals(alarm.triggerAtMs, alarmIntent.getLongExtra(StepIntents.EXTRA_DUE_AT_EPOCH_MS, 0))

        onBackgroundThread { stepTracking().update(StepTrackingSettings(enabled = false, dailyGoal = 8_000)) }

        assertTrue(alarms(application).isEmpty())
    }

    @Test
    fun aBootReadsTheCounterOnceAndSchedulesTheNextReading() {
        addStepCounter()
        grantActivityRecognition()
        onBackgroundThread { stepTracking().update(StepTrackingSettings(enabled = true, dailyGoal = 8_000)) }

        // Robolectric's sensor manager only reports values sent to its listeners, so each value is sent once the
        // receiver's reading has registered one.
        sendBootCompleted()
        sendStepCounter(4_000f)
        awaitCondition { shadowOf(sensorManager).listeners.isEmpty() }
        sendBootCompleted()
        sendStepCounter(4_300f)

        awaitCondition { onBackgroundThread { stepsOn(monday) } == 300 }
        awaitCondition { shadowOf(sensorManager).listeners.isEmpty() }
        assertEquals(Instant.parse("2027-01-04T22:50:00Z"), alarms(application).single().triggerInstant())
    }

    @Test
    fun aDailyReadingDeliveredAfterMidnightCreditsTheDayItWasDueOn() {
        addStepCounter()
        grantActivityRecognition()
        onBackgroundThread { stepTracking().update(StepTrackingSettings(enabled = true, dailyGoal = 8_000)) }
        sendBootCompleted()
        sendStepCounter(4_000f)
        awaitCondition { shadowOf(sensorManager).listeners.isEmpty() }
        // Tuesday 00:40 in Madrid; the alarm was due on Monday at 23:50.
        application.now = Instant.parse("2027-01-04T23:40:00Z")

        application.sendBroadcast(
            Intent(application, StepReadingReceiver::class.java)
                .setAction(StepIntents.ACTION_STEP_READING_DUE)
                .putExtra(
                    StepIntents.EXTRA_DUE_AT_EPOCH_MS,
                    Instant.parse("2027-01-04T22:50:00Z").toEpochMilliseconds(),
                ),
        )
        shadowOf(Looper.getMainLooper()).idle()
        sendStepCounter(6_500f)

        awaitCondition { onBackgroundThread { stepsOn(monday) } == 2_500 }
        assertEquals(0, onBackgroundThread { stepsOn(LocalDate(2027, 1, 5)) })
    }

    @Test
    fun theReceiverListensToEveryEventThatLosesTheReadingAlarm() {
        listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        ).forEach { action ->
            val receivers =
                application.packageManager.queryBroadcastReceivers(
                    Intent(action).setPackage(application.packageName),
                    0,
                )
            assertTrue(action, receivers.any { it.activityInfo.name == StepReadingReceiver::class.java.name })
        }
    }

    @Test
    fun withoutAStepCounterTheSwitchIsDisabledAndTheCardSaysSo() {
        openProfile()

        composeRule.onNodeWithTag(StepTrackingTags.NO_SENSOR).performScrollTo().assertExists()
        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).assertIsNotEnabled()
    }

    @Test
    fun aDeniedPermissionKeepsCountingOffAndOffersTheSystemSettings() {
        addStepCounter()
        openProfile()

        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).performScrollTo().performClick()
        answerPermissionRequest(granted = false)

        composeRule.waitUntilExactlyOneExists(hasTestTag(StepTrackingTags.PERMISSION_DENIED))
        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).assertIsOff()
        composeRule.onNodeWithTag(StepTrackingTags.OPEN_SETTINGS).performScrollTo().performClick()
        val opened = shadowOf(application).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, opened.action)
        assertFalse(
            onBackgroundThread {
                stepTracking()
                    .status
                    .first()
                    .settings.enabled
            },
        )
    }

    @Test
    fun grantingThePermissionTurnsCountingOn() {
        addStepCounter()
        openProfile()

        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).performScrollTo().performClick()
        answerPermissionRequest(granted = true)

        composeRule.waitUntil { onBackgroundThread { stepTracking().status.first().isActive } }
        composeRule.onNodeWithTag(StepTrackingTags.SWITCH).assertIsOn()
    }

    private fun openProfile() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntilExactlyOneExists(hasTestTag(StepTrackingTags.SECTION))
    }

    private fun addStepCounter() {
        shadowOf(sensorManager).addSensor(ShadowSensor.newInstance(Sensor.TYPE_STEP_COUNTER))
    }

    private fun stepCounter(): Sensor = requireNotNull(sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER))

    private fun sendStepCounter(value: Float) {
        awaitCondition { shadowOf(sensorManager).listeners.isNotEmpty() }
        val event = SensorEventBuilder.newBuilder(stepCounter(), floatArrayOf(value)).setTimestamp(1).build()
        shadowOf(sensorManager).sendSensorEventToListeners(event, stepCounter())
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun sendBootCompleted() {
        application.sendBroadcast(Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(application.packageName))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun grantActivityRecognition() {
        shadowOf(application).grantPermissions(Manifest.permission.ACTIVITY_RECOGNITION)
    }

    /** Checks that the system prompt was shown for ACTIVITY_RECOGNITION and answers it. */
    private fun answerPermissionRequest(granted: Boolean) {
        composeRule.waitForIdle()
        scenario?.onActivity { activity ->
            val request = requireNotNull(shadowOf(activity).lastRequestedPermission) { "No permission was requested" }
            assertEquals(listOf(Manifest.permission.ACTIVITY_RECOGNITION), request.requestedPermissions.toList())
            if (granted) grantActivityRecognition()
            val result = if (granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
            @Suppress("DEPRECATION")
            activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, intArrayOf(result))
        }
    }

    private fun stepTracking(): StepTracking = GlobalContext.get().get()

    private fun profiles(): UserProfileRepository = GlobalContext.get().get()

    private suspend fun stepsOn(date: LocalDate): Int =
        GlobalContext
            .get()
            .get<DailyStepsRepository>()
            .stepsOn(date)
            .first()

    private companion object {
        val monday = LocalDate(2027, 1, 4)

        /** 37 years on Monday, BMR 1285.25: moderate 1992 kcal, sedentary 1542 kcal. */
        val moderateWoman =
            UserProfile(
                birthDate = LocalDate(1990, 1, 4),
                sex = Sex.FEMALE,
                weightKg = 60.0,
                heightCm = 165.0,
                activityLevel = ActivityLevel.MODERATE,
                goal = WeightGoal.MAINTAIN,
            )
    }
}
