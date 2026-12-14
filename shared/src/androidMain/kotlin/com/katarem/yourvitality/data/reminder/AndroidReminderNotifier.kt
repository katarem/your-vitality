package com.katarem.yourvitality.data.reminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.katarem.yourvitality.domain.reminder.ReminderNotifier
import com.katarem.yourvitality.domain.reminder.WorkoutReminder
import com.katarem.yourvitality.platform.NotificationPermission
import com.katarem.yourvitality.resources.Res
import com.katarem.yourvitality.resources.reminders_channel_name
import com.katarem.yourvitality.resources.reminders_notification_text
import com.katarem.yourvitality.resources.reminders_notification_title
import com.katarem.yourvitality.shared.R
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * Posts the reminder on its own channel, always with the same id so a new reminder replaces an old one. Texts are
 * read in the device language at the time the reminder is shown. Tapping it opens the app on Home.
 */
class AndroidReminderNotifier(
    private val context: Context,
    private val permission: NotificationPermission,
) : ReminderNotifier {
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    override suspend fun show(reminder: WorkoutReminder) {
        if (!permission.isGranted()) return
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(Res.string.reminders_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val notification =
            Notification
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_workout)
                .setContentTitle(getString(Res.string.reminders_notification_title, reminder.planName))
                .setContentText(
                    getPluralString(
                        Res.plurals.reminders_notification_text,
                        reminder.exerciseCount,
                        reminder.exerciseCount,
                    ),
                ).setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(openHomeIntent())
                .setAutoCancel(true)
                .build()
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /** The app's launcher activity, brought to the front if it is already open, which then shows Home. */
    private fun openHomeIntent(): PendingIntent? {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launchIntent
            .setAction(ReminderIntents.ACTION_OPEN_HOME)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        return PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "workout_reminders"
        const val NOTIFICATION_ID = 1
    }
}
