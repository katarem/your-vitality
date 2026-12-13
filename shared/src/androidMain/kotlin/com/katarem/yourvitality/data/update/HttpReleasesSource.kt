package com.katarem.yourvitality.data.update

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Reads the repository's releases from the public GitHub REST API, without authentication. */
class HttpReleasesSource(
    private val ioDispatcher: CoroutineDispatcher,
) : ReleasesSource {
    override suspend fun fetchReleasesJson(): String =
        withContext(ioDispatcher) {
            val connection = openGitHubConnection(GitHubUpdateSource.RELEASES_URL)
            try {
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                val status = connection.responseCode
                if (status != HttpURLConnection.HTTP_OK) throw IOException("GitHub releases answered HTTP $status")
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
}

/** An HTTPS connection with timeouts; GitHub rejects API requests without a User-Agent. */
internal fun openGitHubConnection(url: String): HttpURLConnection {
    require(url.startsWith("https://")) { "Only HTTPS is allowed: $url" }
    return (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = TIMEOUT_MILLIS
        readTimeout = TIMEOUT_MILLIS
        setRequestProperty("User-Agent", "YourVitality-Android")
    }
}

private const val TIMEOUT_MILLIS = 15_000
