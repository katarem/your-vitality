package com.katarem.yourvitality.platform

/** Whether the app may post notifications, and a way to the system screen where the user can allow them. */
interface NotificationPermission {
    fun isGranted(): Boolean

    fun openSettings()
}
