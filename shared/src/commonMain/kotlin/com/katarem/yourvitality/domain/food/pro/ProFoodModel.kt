package com.katarem.yourvitality.domain.food.pro

import okio.IOException

/**
 * The Pro food model on this device. Downloading is only started after the user accepts the consent dialog. Main-safe:
 * implementations move the file work off the caller's thread.
 */
interface ProFoodModel {
    fun isInstalled(): Boolean

    /**
     * Downloads the model and installs it only if its checksum matches. [onProgress] receives the bytes received
     * so far.
     * A cancelled or failed download leaves nothing behind and throws an [IOException].
     */
    suspend fun download(onProgress: (downloadedBytes: Long) -> Unit)

    /** Removes the model and any partial download. */
    suspend fun delete()
}

/** The Pro model could not be downloaded or did not match its checksum. */
class ProFoodModelDownloadException(
    message: String,
) : IOException(message)
