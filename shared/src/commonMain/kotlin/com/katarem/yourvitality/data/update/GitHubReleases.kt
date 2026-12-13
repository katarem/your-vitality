package com.katarem.yourvitality.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Repository whose GitHub Releases hold the app's builds. */
object GitHubUpdateSource {
    const val REPOSITORY = "katarem/your-vitality"

    /** Latest releases and prereleases, newest first; enough to cover the open pull requests. */
    const val RELEASES_URL = "https://api.github.com/repos/$REPOSITORY/releases?per_page=50"

    /** APKs are only downloaded from this repository's release assets. */
    const val DOWNLOAD_URL_PREFIX = "https://github.com/$REPOSITORY/releases/download/"

    /** Tag prefix of the prereleases that hold debug builds (`debug-pr-4`, `debug-master`). */
    const val DEBUG_TAG_PREFIX = "debug-"
}

/** Supplies the raw JSON of the GitHub "list releases" endpoint. */
fun interface ReleasesSource {
    suspend fun fetchReleasesJson(): String
}

@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
internal data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
    val size: Long = 0,
)
