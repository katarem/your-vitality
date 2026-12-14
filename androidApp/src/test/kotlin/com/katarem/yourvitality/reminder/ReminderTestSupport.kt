package com.katarem.yourvitality.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import com.katarem.yourvitality.domain.reminder.WorkoutReminderSettings
import com.katarem.yourvitality.domain.reminder.WorkoutReminders
import com.katarem.yourvitality.domain.workout.Exercise
import com.katarem.yourvitality.domain.workout.ExerciseLoad
import com.katarem.yourvitality.domain.workout.TrainingDay
import com.katarem.yourvitality.domain.workout.WorkoutPlan
import com.katarem.yourvitality.domain.workout.WorkoutPlanRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.koin.core.context.GlobalContext
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager.ScheduledAlarm
import kotlin.time.Instant

/** Helpers shared by the reminder tests, which run against the real app wiring and Robolectric's system services. */
internal object ReminderTestSupport {
    private const val TIMEOUT_MILLIS = 5_000L
    private const val POLL_MILLIS = 10L

    val remindersAt18 = WorkoutReminderSettings(enabled = true, time = LocalTime(18, 0))

    private val squat = Exercise("Squat", sets = 4, reps = 8, load = ExerciseLoad.Weighted(60.0))
    private val pushUp = Exercise("Push-up", sets = 3, reps = 15, load = ExerciseLoad.Bodyweight)
    private val lunge = Exercise("Lunge", sets = 3, reps = 12, load = ExerciseLoad.Weighted(12.5))

    /** Trains on Monday (3 exercises) and Thursday. */
    val fullBody =
        WorkoutPlan(
            id = 0,
            name = "Full body",
            days =
                listOf(
                    TrainingDay(DayOfWeek.MONDAY, listOf(squat, pushUp, lunge)),
                    TrainingDay(DayOfWeek.THURSDAY, listOf(pushUp)),
                ),
        )

    /** Trains on Tuesday (1 exercise). */
    val legs = WorkoutPlan(id = 0, name = "Legs", days = listOf(TrainingDay(DayOfWeek.TUESDAY, listOf(lunge))))

    fun reminders(): WorkoutReminders = GlobalContext.get().get()

    fun plans(): WorkoutPlanRepository = GlobalContext.get().get()

    fun grantNotificationPermission(application: Application) {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun alarms(application: Application): List<ScheduledAlarm> =
        shadowOf(application.getSystemService(AlarmManager::class.java)).scheduledAlarms

    fun notifications(application: Application): List<Notification> =
        shadowOf(application.getSystemService(NotificationManager::class.java)).allNotifications

    fun ScheduledAlarm.triggerInstant(): Instant = Instant.fromEpochMilliseconds(triggerAtMs)

    /**
     * Runs [block] off the main thread while pumping the main looper, so work the storage layer or a receiver posts
     * to the main thread still runs.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> onBackgroundThread(block: suspend () -> T): T {
        val result = CoroutineScope(Dispatchers.IO).async { block() }
        awaitCondition { result.isCompleted }
        return result.getCompleted()
    }

    /** Pumps the main looper until [condition] holds; fails after a few seconds. */
    fun awaitCondition(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MILLIS
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            check(System.currentTimeMillis() < deadline) { "Condition not met within $TIMEOUT_MILLIS ms" }
            Thread.sleep(POLL_MILLIS)
        }
    }
}
