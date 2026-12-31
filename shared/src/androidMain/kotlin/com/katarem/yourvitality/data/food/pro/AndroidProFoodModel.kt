package com.katarem.yourvitality.data.food.pro

import com.katarem.yourvitality.domain.food.pro.ProFoodModel
import com.katarem.yourvitality.domain.food.pro.ProFoodModelDownloadException
import com.katarem.yourvitality.domain.food.pro.ProFoodModelSpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Keeps the Pro model in the app's private files directory, so uninstalling the app removes it. The download goes to a
 * partial file that only becomes the model once its SHA-256 matches; any other outcome deletes the partial file.
 */
class AndroidProFoodModel(
    private val modelsDirectory: File,
    private val ioDispatcher: CoroutineDispatcher,
) : ProFoodModel {
    /** The installed model file; it exists only once [isInstalled] is true. */
    val modelFile: File
        get() = modelsDirectory.resolve(ProFoodModelSpec.FILE_NAME)

    private val partialFile: File
        get() = modelsDirectory.resolve("${ProFoodModelSpec.FILE_NAME}.part")

    override fun isInstalled(): Boolean = modelFile.isFile && modelFile.length() == ProFoodModelSpec.SIZE_BYTES

    override suspend fun download(onProgress: (downloadedBytes: Long) -> Unit) {
        withContext(ioDispatcher) {
            modelsDirectory.mkdirs()
            var installed = false
            try {
                fetchInto(partialFile, onProgress)
                if (!partialFile.hasSha256(ProFoodModelSpec.SHA256)) {
                    throw ProFoodModelDownloadException("The Pro model does not match its checksum")
                }
                modelFile.delete()
                if (!partialFile.renameTo(modelFile)) {
                    throw ProFoodModelDownloadException("The Pro model could not be installed")
                }
                installed = true
            } finally {
                // Cancelled, failed or rejected: nothing partial is kept.
                if (!installed) partialFile.delete()
            }
        }
    }

    override suspend fun delete() {
        withContext(ioDispatcher) {
            modelFile.delete()
            partialFile.delete()
        }
    }

    /** Path of the installed model, for LiteRT-LM. Only meaningful once [isInstalled] is true. */
    fun modelPath(): String = modelFile.absolutePath

    private suspend fun fetchInto(
        target: File,
        onProgress: (Long) -> Unit,
    ) {
        val connection = openHttpsConnection(ProFoodModelSpec.DOWNLOAD_URL)
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw ProFoodModelDownloadException("The Pro model download answered HTTP $status")
            }
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    copyReportingProgress(input, output, onProgress)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun copyReportingProgress(
        input: InputStream,
        output: OutputStream,
        onProgress: (Long) -> Unit,
    ) {
        val buffer = ByteArray(BUFFER_BYTES)
        var copied = 0L
        var reported = 0L
        while (true) {
            // A blocking read does not notice cancellation, so the loop checks for it between reads.
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            copied += read
            // Reporting every few megabytes keeps the screen from being redrawn for every buffer.
            if (copied - reported >= PROGRESS_STEP_BYTES) {
                reported = copied
                onProgress(copied)
            }
        }
        onProgress(copied)
    }

    private fun openHttpsConnection(url: String): HttpURLConnection {
        require(url.startsWith("https://")) { "Only HTTPS is allowed: $url" }
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("User-Agent", "YourVitality-Android")
        }
    }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024
        const val PROGRESS_STEP_BYTES = 4L * 1024 * 1024
        const val TIMEOUT_MILLIS = 30_000
    }
}

/**
 * Whether the file's SHA-256, in lowercase hexadecimal, is [expected]. The file is read in pieces, never whole.
 */
fun File.hasSha256(expected: String): Boolean {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(HASH_BUFFER_BYTES)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { hexOf(it) } == expected
}

private const val HASH_BUFFER_BYTES = 64 * 1024
private const val BYTE_MASK = 0xff
private const val HEX_RADIX = 16

private fun hexOf(byte: Byte): String = (byte.toInt() and BYTE_MASK).toString(HEX_RADIX).padStart(2, '0')
