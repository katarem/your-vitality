package com.katarem.yourvitality.data.update

import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.InstalledBuild
import com.katarem.yourvitality.domain.update.ReleaseVersionCode
import com.katarem.yourvitality.domain.update.UpdateChannel
import com.katarem.yourvitality.domain.update.UpdateRepository
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okio.IOException

/**
 * Reads the builds published in the repository's GitHub Releases:
 * - release channel: the newest non-prerelease tagged `vX.Y.Z` with an `.apk` asset;
 * - debug channel: prereleases tagged `debug-…` with an asset `your-vitality-debug-<versionCode>.apk`.
 *
 * Only builds with a higher versionCode than the installed one are offered, since Android refuses to install an
 * older build over a newer one.
 */
class GitHubUpdateRepository(
    private val source: ReleasesSource,
    private val installed: InstalledBuild,
) : UpdateRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun availableUpdates(): List<AvailableUpdate> {
        val releases = parse(source.fetchReleasesJson()).filterNot { it.draft }
        val candidates =
            when (installed.channel) {
                UpdateChannel.RELEASE -> {
                    listOfNotNull(
                        releases.mapNotNull(::releaseUpdate).maxByOrNull { it.versionCode },
                    )
                }

                UpdateChannel.DEBUG -> {
                    releases.mapNotNull(::debugUpdate)
                }
            }
        return candidates
            .filter { it.versionCode > installed.versionCode }
            .sortedByDescending { it.versionCode }
    }

    private fun parse(body: String): List<GitHubRelease> =
        try {
            json.decodeFromString<List<GitHubRelease>>(body)
        } catch (error: SerializationException) {
            throw IOException("Unexpected GitHub releases response", error)
        } catch (error: IllegalArgumentException) {
            throw IOException("Unexpected GitHub releases response", error)
        }

    private fun releaseUpdate(release: GitHubRelease): AvailableUpdate? {
        val versionCode = ReleaseVersionCode.of(release.tagName)?.takeUnless { release.prerelease }
        val apk = release.assets.firstOrNull { it.name.endsWith(APK_EXTENSION) && it.isTrusted() }
        if (versionCode == null || apk == null) return null
        val versionName = release.tagName.removePrefix("v")
        return AvailableUpdate(
            versionName = versionName,
            versionCode = versionCode,
            title = release.name?.takeIf { it.isNotBlank() } ?: versionName,
            apkUrl = apk.downloadUrl,
            apkSizeBytes = apk.size,
        )
    }

    private fun debugUpdate(release: GitHubRelease): AvailableUpdate? {
        val isDebugBuild = release.prerelease && release.tagName.startsWith(GitHubUpdateSource.DEBUG_TAG_PREFIX)
        val apk = release.assets.firstOrNull { debugApkName.matches(it.name) && it.isTrusted() }
        if (!isDebugBuild || apk == null) return null
        return AvailableUpdate(
            versionName = release.tagName.removePrefix(GitHubUpdateSource.DEBUG_TAG_PREFIX),
            versionCode = checkNotNull(debugApkName.matchEntire(apk.name)).groupValues[1].toLong(),
            title = release.name?.takeIf { it.isNotBlank() } ?: release.tagName,
            apkUrl = apk.downloadUrl,
            apkSizeBytes = apk.size,
        )
    }

    /** Ignores any asset that would be downloaded from outside this repository's releases. */
    private fun GitHubAsset.isTrusted(): Boolean = downloadUrl.startsWith(GitHubUpdateSource.DOWNLOAD_URL_PREFIX)

    private companion object {
        const val APK_EXTENSION = ".apk"
        val debugApkName = Regex("""^your-vitality-debug-(\d{1,10})\.apk$""")
    }
}
