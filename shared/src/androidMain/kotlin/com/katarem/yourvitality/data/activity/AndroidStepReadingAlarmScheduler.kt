package com.katarem.yourvitality.data.activity

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.katarem.yourvitality.domain.activity.StepReadingAlarmScheduler
import kotlin.time.Instant

/**
 * An inexact alarm that may fire in Doze (`setAndAllowWhileIdle`), like the workout reminders (ADR 0002): no special
 * permission is needed. It may arrive late, even after midnight, so the intent carries the instant it was due
 * ([StepIntents.EXTRA_DUE_AT_EPOCH_MS]) and the reading is credited to that day. Always the same PendingIntent (the
 * extras do not tell PendingIntents apart), so scheduling replaces the previous alarm.
 */
class AndroidStepReadingAlarmScheduler(
    private val context: Context,
) : StepReadingAlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun scheduleAt(instant: Instant) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            instant.toEpochMilliseconds(),
            alarmIntent(dueAtEpochMs = instant.toEpochMilliseconds()),
        )
    }

    override fun cancel() {
        alarmManager.cancel(alarmIntent())
    }

    private fun alarmIntent(dueAtEpochMs: Long? = null): PendingIntent {
        val intent = Intent(context, StepReadingReceiver::class.java).setAction(StepIntents.ACTION_STEP_READING_DUE)
        dueAtEpochMs?.let { intent.putExtra(StepIntents.EXTRA_DUE_AT_EPOCH_MS, it) }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val REQUEST_CODE = 2
    }
}
