package com.katarem.yourvitality.data.update

import com.katarem.yourvitality.domain.update.AvailableUpdate
import com.katarem.yourvitality.domain.update.InstalledBuild
import com.katarem.yourvitality.domain.update.UpdateChannel
import kotlinx.coroutines.test.runTest
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GitHubUpdateRepositoryTest {
    @Test
    fun releaseBuildIsOfferedOnlyTheLatestNewerRelease() =
        runTest {
            val repository = repository(UpdateChannel.RELEASE, installedVersionCode = 1_001_000)

            assertEquals(
                listOf(
                    AvailableUpdate(
                        versionName = "1.3.0",
                        versionCode = 1_003_000,
                        title = "v1.3.0",
                        apkUrl = "$DOWNLOADS/v1.3.0/your-vitality-1.3.0.apk",
                        apkSizeBytes = 12_000_000,
                    ),
                ),
                repository.availableUpdates(),
            )
        }

    @Test
    fun releaseBuildOnTheLatestVersionIsUpToDate() =
        runTest {
            val repository = repository(UpdateChannel.RELEASE, installedVersionCode = 1_003_000)

            assertTrue(repository.availableUpdates().isEmpty())
        }

    @Test
    fun debugBuildIsOfferedEveryNewerDebugBuildNewestFirst() =
        runTest {
            val repository = repository(UpdateChannel.DEBUG, installedVersionCode = 29_000_100)

            val updates = repository.availableUpdates()

            assertEquals(listOf(29_000_300L, 29_000_200L), updates.map { it.versionCode })
            assertEquals(listOf("PR #7: in-app updates", "master"), updates.map { it.title })
            assertEquals("pr-7", updates.first().versionName)
            assertEquals("$DOWNLOADS/debug-pr-7/your-vitality-debug-29000300.apk", updates.first().apkUrl)
        }

    @Test
    fun assetsOutsideTheRepositoryReleasesAreIgnored() =
        runTest {
            val json =
                """
                [{"tag_name": "v9.0.0", "prerelease": false, "assets": [
                  {"name": "your-vitality-9.0.0.apk", "browser_download_url": "https://evil.example/app.apk", "size": 1}
                ]}]
                """.trimIndent()
            val repository = GitHubUpdateRepository({ json }, installed(UpdateChannel.RELEASE, 1))

            assertTrue(repository.availableUpdates().isEmpty())
        }

    @Test
    fun unexpectedResponseIsAnIoError() =
        runTest {
            val repository = GitHubUpdateRepository({ """{"message": "API rate limit exceeded"}""" }, installed())

            assertFailsWith<IOException> { repository.availableUpdates() }
        }

    @Test
    fun unreachableSourceIsAnIoError() =
        runTest {
            val repository = GitHubUpdateRepository({ throw IOException("offline") }, installed())

            assertFailsWith<IOException> { repository.availableUpdates() }
        }

    private fun repository(
        channel: UpdateChannel,
        installedVersionCode: Long,
    ) = GitHubUpdateRepository({ RELEASES_JSON }, installed(channel, installedVersionCode))

    private fun installed(
        channel: UpdateChannel = UpdateChannel.RELEASE,
        versionCode: Long = 1,
    ) = InstalledBuild(versionName = "installed", versionCode = versionCode, channel = channel)

    private companion object {
        const val DOWNLOADS = "https://github.com/katarem/your-vitality/releases/download"

        // Shaped like the GitHub "list releases" response, trimmed to the fields that matter plus noise.
        val RELEASES_JSON =
            """
            [
              {"tag_name": "debug-pr-7", "name": "PR #7: in-app updates", "draft": false, "prerelease": true,
               "html_url": "https://github.com/katarem/your-vitality/releases/tag/debug-pr-7",
               "assets": [{"name": "your-vitality-debug-29000300.apk", "size": 13000000,
                 "browser_download_url": "$DOWNLOADS/debug-pr-7/your-vitality-debug-29000300.apk"}]},
              {"tag_name": "debug-master", "name": "master", "draft": false, "prerelease": true,
               "assets": [{"name": "your-vitality-debug-29000200.apk", "size": 13000000,
                 "browser_download_url": "$DOWNLOADS/debug-master/your-vitality-debug-29000200.apk"}]},
              {"tag_name": "debug-pr-5", "name": "PR #5: old", "draft": false, "prerelease": true,
               "assets": [{"name": "your-vitality-debug-29000050.apk", "size": 13000000,
                 "browser_download_url": "$DOWNLOADS/debug-pr-5/your-vitality-debug-29000050.apk"}]},
              {"tag_name": "v2.0.0", "name": "v2.0.0", "draft": true, "prerelease": false,
               "assets": [{"name": "your-vitality-2.0.0.apk", "size": 12000000,
                 "browser_download_url": "$DOWNLOADS/v2.0.0/your-vitality-2.0.0.apk"}]},
              {"tag_name": "v1.3.0", "name": "v1.3.0", "draft": false, "prerelease": false,
               "assets": [{"name": "your-vitality-1.3.0.apk", "size": 12000000,
                 "browser_download_url": "$DOWNLOADS/v1.3.0/your-vitality-1.3.0.apk"}]},
              {"tag_name": "v1.2.0", "name": "v1.2.0", "draft": false, "prerelease": false, "assets": []},
              {"tag_name": "v1.1.0", "name": "v1.1.0", "draft": false, "prerelease": false,
               "assets": [{"name": "your-vitality-1.1.0.apk", "size": 11000000,
                 "browser_download_url": "$DOWNLOADS/v1.1.0/your-vitality-1.1.0.apk"}]}
            ]
            """.trimIndent()
    }
}
