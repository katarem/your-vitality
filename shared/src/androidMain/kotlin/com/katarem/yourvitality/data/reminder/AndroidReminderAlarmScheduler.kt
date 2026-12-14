package com.katarem.yourvitality.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.katarem.yourvitality.domain.reminder.ReminderAlarmScheduler
import kotlin.time.Instant

/**
 * An inexact alarm that may fire in Doze (`setAndAllowWhileIdle`): no special permission is needed and the system
 * may deliver it a few minutes late, which is fine for a nudge to train (see ADR 0002). Always the same
 * PendingIntent, so scheduling replaces the previous alarm.
 */
class AndroidReminderAlarmScheduler(
    private val context: Context,
) : ReminderAlarmScheduler {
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
            Intent(context, ReminderReceiver::class.java).setAction(ReminderIntents.ACTION_REMINDER_DUE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private companion object {
        const val REQUEST_CODE = 1
    }
}
