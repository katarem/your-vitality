package com.katarem.yourvitality.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.katarem.yourvitality.di.ApplicationScope
import com.katarem.yourvitality.domain.reminder.WorkoutReminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import okio.IOException
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Handles the reminder alarm and the system events after which a pending alarm is lost or wrong: a reboot, a clock
 * or time zone change and an app update. In every case today's reminder is delivered if it is due and was missed,
 * and the next alarm is scheduled. Declared non-exported in the app manifest: only the system and this app's own
 * alarm can reach it.
 */
class ReminderReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val reminders: WorkoutReminders by inject()
    private val applicationScope: CoroutineScope by inject(ApplicationScope)

    @Suppress("SwallowedException")
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in HANDLED_ACTIONS) return
        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                reminders.deliverDueReminder()
            } catch (error: IOException) {
                // Storage could not be read; the next app start or system event schedules the alarm again.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val HANDLED_ACTIONS =
            setOf(
                ReminderIntents.ACTION_REMINDER_DUE,
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
            )
    }
}
