package com.katarem.yourvitality.data.activity

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.katarem.yourvitality.domain.activity.StepReadingAlarmScheduler
import kotlin.time.Instant

/**
 * An inexact alarm that may fire in Doze (`setAndAllowWhileIdle`), like the workout reminders (ADR 0002): no special
 * permission is needed and a few minutes' delay only moves those minutes' steps to the next day. Always the same
 * PendingIntent, so scheduling replaces the previous alarm.
 */
class AndroidStepReadingAlarmScheduler(
    private val context: Context,
) : StepReadingAlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun scheduleAt(instant: Instant) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, instant.toEpochMilliseconds(), alarmIntent())
    }

    override fun cancel() {
        alarmManager.cancel(alarmIntent())
    }

    private fun alarmIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, StepReadingReceiver::class.java).setAction(StepIntents.ACTION_STEP_READING_DUE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private companion object {
        const val REQUEST_CODE = 2
    }
}
