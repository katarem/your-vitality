package com.katarem.yourvitality

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.katarem.yourvitality.ui.update.UpdatesTags
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The updater with the real app wiring and fake GitHub releases. The build under test is version code 1, so any
 * published build is newer; a debug build follows the debug prereleases and a release build follows the releases.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class UpdatesFlowTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val application = RuntimeEnvironment.getApplication() as TestYourVitalityApplication
    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
        stopKoin()
    }

    @Test
    fun updateFoundAtLaunchIsPromptedAndInstalledFromProfile() {
        application.releasesJson = RELEASES_JSON
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntilExactlyOneExists(hasTestTag(UpdatesTags.PROMPT))
        composeRule.onNodeWithTag(UpdatesTags.PROMPT_VIEW).performClick()

        val expected = if (BuildConfig.DEBUG) DEBUG_VERSION_CODE else RELEASE_VERSION_CODE
        composeRule.waitUntilExactlyOneExists(hasTestTag(UpdatesTags.install(expected)))
        composeRule.onNodeWithTag(UpdatesTags.install(expected)).performScrollTo().performClick()

        composeRule.waitUntil { application.updateInstaller.installed.isNotEmpty() }
        assertEquals(listOf(expected), application.updateInstaller.installed.map { it.versionCode })
    }

    @Test
    fun withoutNewerBuildsTheUserIsToldTheyAreUpToDate() {
        scenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.onNodeWithTag(UpdatesTags.CHECK).performScrollTo().performClick()

        composeRule.waitUntilExactlyOneExists(hasText("You are up to date."))
        composeRule.onNodeWithTag(UpdatesTags.PROMPT).assertDoesNotExist()
    }

    private companion object {
        const val DEBUG_VERSION_CODE = 29_000_300L
        const val RELEASE_VERSION_CODE = 1_002_000L
        const val DOWNLOADS = "https://github.com/katarem/your-vitality/releases/download"

        val RELEASES_JSON =
            """
            [
              {"tag_name": "debug-pr-7", "name": "PR #7: in-app updates", "prerelease": true,
               "assets": [{"name": "your-vitality-debug-$DEBUG_VERSION_CODE.apk", "size": 13000000,
                 "browser_download_url": "$DOWNLOADS/debug-pr-7/your-vitality-debug-$DEBUG_VERSION_CODE.apk"}]},
              {"tag_name": "v1.2.0", "name": "v1.2.0", "prerelease": false,
               "assets": [{"name": "your-vitality-1.2.0.apk", "size": 12000000,
                 "browser_download_url": "$DOWNLOADS/v1.2.0/your-vitality-1.2.0.apk"}]}
            ]
            """.trimIndent()
    }
}
