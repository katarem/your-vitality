package com.katarem.yourvitality.data.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.InstallRequest
import com.katarem.yourvitality.domain.update.UpdateInstaller
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection

/**
 * Streams the APK straight into a [PackageInstaller] session and commits it; the system then asks the user to
 * confirm (see [InstallResultReceiver]). Android only accepts it as an update when the package name and the signing
 * key match the installed app, so a release build only takes releases and a debug build only takes debug builds.
 */
class AndroidUpdateInstaller(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : UpdateInstaller {
    override val installFailures: Flow<Unit> = InstallResultReceiver.failures

    override suspend fun downloadAndInstall(
        update: AvailableUpdate,
        onProgress: (Float) -> Unit,
    ): InstallRequest {
        require(update.apkUrl.startsWith(GitHubUpdateSource.DOWNLOAD_URL_PREFIX)) {
            "Refusing to download an update from outside the app's releases: ${update.apkUrl}"
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            openInstallPermissionSettings()
            return InstallRequest.NEEDS_INSTALL_PERMISSION
        }
        withContext(ioDispatcher) { installIntoSession(update, onProgress) }
        return InstallRequest.STARTED
    }

    private suspend fun installIntoSession(
        update: AvailableUpdate,
        onProgress: (Float) -> Unit,
    ) {
        val packageInstaller = context.packageManager.packageInstaller
        val params =
            PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (update.apkSizeBytes > 0) setSize(update.apkSizeBytes)
            }
        val sessionId = packageInstaller.createSession(params)
        var committed = false
        try {
            packageInstaller.openSession(sessionId).use { session ->
                session.openWrite(APK_NAME_IN_SESSION, 0, update.apkSizeBytes.takeIf { it > 0 } ?: -1).use { output ->
                    download(update, output, onProgress)
                    session.fsync(output)
                }
                session.commit(installStatusReceiver(sessionId))
                committed = true
            }
        } finally {
            // Covers download errors and cancellation: an uncommitted session would keep the partial APK.
            if (!committed) packageInstaller.abandonSession(sessionId)
        }
    }

    private suspend fun download(
        update: AvailableUpdate,
        output: OutputStream,
        onProgress: (Float) -> Unit,
    ) {
        val connection = openGitHubConnection(update.apkUrl)
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw IOException("APK download answered HTTP $status")
            val totalBytes = connection.contentLengthLong.takeIf { it > 0 } ?: update.apkSizeBytes
            connection.inputStream.use { input -> copyWithProgress(input, output, totalBytes, onProgress) }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun copyWithProgress(
        input: InputStream,
        output: OutputStream,
        totalBytes: Long,
        onProgress: (Float) -> Unit,
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        var copiedBytes = 0L
        var reportedPercent = -1
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            copiedBytes += read
            if (totalBytes > 0) {
                val percent = (copiedBytes * PERCENT / totalBytes).toInt()
                // Reports each whole percent once instead of on every buffer.
                if (percent != reportedPercent) {
                    reportedPercent = percent
                    onProgress(percent.coerceAtMost(PERCENT.toInt()) / PERCENT.toFloat())
                }
            }
        }
    }

    private fun installStatusReceiver(sessionId: Int): IntentSender {
        val intent = Intent(context, InstallResultReceiver::class.java).setPackage(context.packageName)
        // Mutable so the system can add the install status and the confirmation intent.
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent
            .getBroadcast(context, sessionId, intent, PendingIntent.FLAG_UPDATE_CURRENT or mutable)
            .intentSender
    }

    private fun openInstallPermissionSettings() {
        val intent =
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private companion object {
        const val APK_NAME_IN_SESSION = "base.apk"
        const val BUFFER_SIZE = 64 * 1024
        const val PERCENT = 100L
    }
}
