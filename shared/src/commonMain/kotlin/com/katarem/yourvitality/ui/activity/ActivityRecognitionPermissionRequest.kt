package com.katarem.yourvitality.ui.activity

import androidx.compose.runtime.Composable

/**
 * Returns a function that shows the system prompt to allow reading physical activity, where the platform has one,
 * and calls [onFinished] once the user answers (immediately where there is no prompt).
 */
@Composable
expect fun rememberActivityRecognitionPermissionRequest(onFinished: () -> Unit): () -> Unit
