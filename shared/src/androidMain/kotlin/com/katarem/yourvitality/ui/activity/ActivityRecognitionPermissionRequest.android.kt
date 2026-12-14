package com.katarem.yourvitality.ui.activity

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** Android 10 and later ask for ACTIVITY_RECOGNITION; earlier versions read the step counter without a prompt. */
@Composable
actual fun rememberActivityRecognitionPermissionRequest(onFinished: () -> Unit): () -> Unit {
    val currentOnFinished by rememberUpdatedState(onFinished)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return { currentOnFinished() }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { currentOnFinished() }
    return { launcher.launch(Manifest.permission.ACTIVITY_RECOGNITION) }
}
