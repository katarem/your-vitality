package com.katarem.yourvitality.reminder

import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import com.katarem.yourvitality.TestYourVitalityApplication
import com.katarem.yourvitality.domain.reminder.ReminderAlarmScheduler
import com.katarem.yourvitality.reminder.ReminderTestSupport.alarms
import com.katarem.yourvitality.reminder.ReminderTestSupport.awaitCondition
import com.katarem.yourvitality.reminder.ReminderTestSupport.fullBody
import com.katarem.yourvitality.reminder.ReminderTestSupport.grantNotificationPermission
import com.katarem.yourvitality.reminder.ReminderTestSupport.notifications
import com.katarem.yourvitality.reminder.ReminderTestSupport.onBackgroundThread
import com.katarem.yourvitality.reminder.ReminderTestSupport.plans
import com.katarem.yourvitality.reminder.ReminderTestSupport.reminders
import com.katarem.yourvitality.reminder.ReminderTestSupport.remindersAt18
import com.katarem.yourvitality.reminder.ReminderTestSupport.triggerInstant
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.time.Instant

/**
 * System events after which the pending alarm is gone or wrong, and the missed reminder of the day. Reminders are on
 * at 18:00 and set on Monday 2027-01-04 at 10:00 Madrid; "Full body" trains on Monday.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class ReminderRescheduleTest {
    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun theReceiverListensToEveryEventThatLosesOrShiftsTheAlarm() {
        SYSTEM_EVENTS.forEach { action ->
            val receivers =
                application.packageManager.queryBroadcastReceivers(
                    Intent(action).setPackage(application.packageName),
                    0,
                )

            assertTrue(
                "No receiver for $action",
                receivers.any { it.activityInfo.name == "com.katarem.yourvitality.data.reminder.ReminderReceiver" },
            )
        }
    }

    @Test
    fun everySystemEventRecreatesTheLostAlarm() {
        onBackgroundThread { reminders().update(remindersAt18) }

        SYSTEM_EVENTS.forEach { action ->
            scheduler().cancel()

            sendAndAwaitAlarm(action)

            assertEquals(
                action,
                listOf(Instant.parse("2027-01-04T17:00:00Z")),
                alarms(application).map { it.triggerInstant() },
            )
        }
    }

    @Test
    fun aTimeZoneChangeMovesTheAlarmToTheNewLocalTime() {
        onBackgroundThread { reminders().update(remindersAt18) }
        application.timeZone = TimeZone.of("America/New_York")

        sendAndAwaitAlarm(Intent.ACTION_TIMEZONE_CHANGED, until = { it == Instant.parse("2027-01-04T23:00:00Z") })

        assertEquals(listOf(Instant.parse("2027-01-04T23:00:00Z")), alarms(application).map { it.triggerInstant() })
    }

    @Test
    fun withRemindersOffABootLeavesNoAlarm() {
        // An alarm left over from before reminders were turned off; the receiver must remove it.
        scheduler().scheduleAt(Instant.parse("2027-01-04T17:00:00Z"))

        application.sendBroadcast(Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(application.packageName))

        awaitCondition { alarms(application).isEmpty() }
    }

    @Test
    fun aReminderMissedWhileTheDeviceWasOffIsShownAfterBootTheSameDay() {
        grantNotificationPermission(application)
        onBackgroundThread {
            plans().save(fullBody)
            reminders().update(remindersAt18)
        }
        // The device was off at 18:00 and boots at 23:30.
        application.now = Instant.parse("2027-01-04T22:30:00Z")
        scheduler().cancel()

        sendAndAwaitAlarm(Intent.ACTION_BOOT_COMPLETED)

        val notification = notifications(application).single()
        assertEquals("Time to train: Full body", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(listOf(Instant.parse("2027-01-05T17:00:00Z")), alarms(application).map { it.triggerInstant() })
    }

    @Test
    fun theMissedReminderIsShownOnlyOnce() {
        grantNotificationPermission(application)
        onBackgroundThread {
            plans().save(fullBody)
            reminders().update(remindersAt18)
        }
        application.now = Instant.parse("2027-01-04T18:00:00Z")
        scheduler().cancel()
        sendAndAwaitAlarm(Intent.ACTION_BOOT_COMPLETED)
        assertEquals(1, notifications(application).size)
        application.getSystemService(NotificationManager::class.java).cancelAll()
        scheduler().cancel()

        sendAndAwaitAlarm(Intent.ACTION_BOOT_COMPLETED)

        assertTrue(notifications(application).isEmpty())
    }

    @Test
    fun noMissedReminderIsShownBeforeTheReminderTime() {
        grantNotificationPermission(application)
        onBackgroundThread {
            plans().save(fullBody)
            reminders().update(remindersAt18)
        }
        scheduler().cancel()

        sendAndAwaitAlarm(Intent.ACTION_BOOT_COMPLETED)

        assertTrue(notifications(application).isEmpty())
    }

    private fun scheduler(): ReminderAlarmScheduler = GlobalContext.get().get()

    /**
     * Sends [action] as the system would and waits for the receiver to schedule an alarm (by default any), which it
     * does as its last step.
     */
    private fun sendAndAwaitAlarm(
        action: String,
        until: (Instant) -> Boolean = { true },
    ) {
        application.sendBroadcast(Intent(action).setPackage(application.packageName))
        awaitCondition { alarms(application).any { until(it.triggerInstant()) } }
    }

    private companion object {
        val SYSTEM_EVENTS =
            listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
            )
    }
}
