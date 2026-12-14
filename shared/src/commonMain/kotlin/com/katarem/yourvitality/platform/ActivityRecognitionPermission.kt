package com.katarem.yourvitality.platform

/** Whether the app may read the step counter, and a way to the system screen where the user can allow it. */
interface ActivityRecognitionPermission {
    fun isGranted(): Boolean

    fun openSettings()
}
