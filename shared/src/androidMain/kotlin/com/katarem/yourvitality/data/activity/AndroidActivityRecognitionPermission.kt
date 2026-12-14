package com.katarem.yourvitality.data.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.katarem.yourvitality.platform.ActivityRecognitionPermission

/** Reading the step counter needs ACTIVITY_RECOGNITION from Android 10 on; earlier versions need no permission. */
class AndroidActivityRecognitionPermission(
    private val context: Context,
) : ActivityRecognitionPermission {
    override fun isGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    /** The app's own settings screen, where its permissions are listed. */
    override fun openSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
