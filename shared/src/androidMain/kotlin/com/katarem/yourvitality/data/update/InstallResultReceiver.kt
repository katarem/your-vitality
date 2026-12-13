package com.katarem.yourvitality.data.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Receives the status of an install session committed by [AndroidUpdateInstaller]. Declared non-exported in the
 * app manifest, so only the system, through the session's PendingIntent, can reach it.
 */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            // The system installer's confirmation screen; the app is in the foreground, since the user just
            // tapped Install, so it may start it.
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                intent.confirmationIntent()?.let { confirmation ->
                    context.startActivity(confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } ?: mutableFailures.tryEmit(Unit)
            }

            // The app is being replaced; nothing left to do.
            PackageInstaller.STATUS_SUCCESS -> {
                Unit
            }

            else -> {
                mutableFailures.tryEmit(Unit)
            }
        }
    }

    private fun Intent.confirmationIntent(): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_INTENT)
        }

    companion object {
        private val mutableFailures = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        /** Install sessions that ended in failure or were cancelled by the user. */
        val failures: SharedFlow<Unit> = mutableFailures.asSharedFlow()
    }
}
