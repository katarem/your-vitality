package com.katarem.yourvitality.data.reminder

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.katarem.yourvitality.platform.NotificationPermission

/** Notifications need the runtime permission from Android 13 on, and the user can block them in any version. */
class AndroidNotificationPermission(
    private val context: Context,
) : NotificationPermission {
    override fun isGranted(): Boolean {
        val permissionGranted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permissionGranted && context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }

    override fun openSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
