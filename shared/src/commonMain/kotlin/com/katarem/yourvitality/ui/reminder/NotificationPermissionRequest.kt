package com.katarem.yourvitality.ui.reminder

import androidx.compose.runtime.Composable

/**
 * Returns a function that shows the system prompt to allow notifications, where the platform has one, and calls
 * [onFinished] once the user answers (immediately where there is no prompt).
 */
@Composable
expect fun rememberNotificationPermissionRequest(onFinished: () -> Unit): () -> Unit
