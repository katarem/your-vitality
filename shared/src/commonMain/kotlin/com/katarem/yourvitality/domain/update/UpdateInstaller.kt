package com.katarem.yourvitality.domain.update

import kotlinx.coroutines.flow.Flow
import okio.IOException

/** Downloads an update and hands it to the system installer, which asks the user to confirm. */
interface UpdateInstaller {
    /**
     * Failures reported by the system installer after [downloadAndInstall] returned
     * [InstallRequest.STARTED], e.g. the user cancelling or a corrupt APK. On success the app is replaced.
     */
    val installFailures: Flow<Unit>

    /**
     * Downloads the APK of [update], reporting progress from 0 to 1, and starts its installation.
     *
     * @throws IOException when the download fails.
     */
    suspend fun downloadAndInstall(
        update: AvailableUpdate,
        onProgress: (Float) -> Unit,
    ): InstallRequest
}

enum class InstallRequest {
    /** The system installer took over and asks the user to confirm. */
    STARTED,

    /** The user must first allow this app to install apps; the system settings screen was opened for that. */
    NEEDS_INSTALL_PERMISSION,
}
