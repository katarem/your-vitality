package com.katarem.yourvitality.ui.reminder

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** Android 13 and later ask for POST_NOTIFICATIONS; earlier versions have no prompt. */
@Composable
actual fun rememberNotificationPermissionRequest(onFinished: () -> Unit): () -> Unit {
    val currentOnFinished by rememberUpdatedState(onFinished)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return { currentOnFinished() }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { currentOnFinished() }
    return { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}
