package com.katarem.yourvitality.data.reminder

/** Intent actions of workout reminders. */
object ReminderIntents {
    /** Sent by the reminder alarm to [ReminderReceiver]. */
    const val ACTION_REMINDER_DUE = "com.katarem.yourvitality.action.REMINDER_DUE"

    /** Opens the app on Home; set on the notification's tap intent. */
    const val ACTION_OPEN_HOME = "com.katarem.yourvitality.action.OPEN_HOME"
}
