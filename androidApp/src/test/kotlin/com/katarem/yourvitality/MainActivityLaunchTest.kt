package com.katarem.yourvitality

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner

/** Smoke test: the app starts and renders its home screen. */
@RunWith(RobolectricTestRunner::class)
class MainActivityLaunchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        stopKoin()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun launchShowsHomeScreen() {
        composeRule.onNodeWithText("Ready to train today?").assertIsDisplayed()
        // Today's workout is read on the IO dispatcher, so it may appear a little after the first frame.
        composeRule.waitUntilAtLeastOneExists(hasText("No workout plan yet"), TIMEOUT_MILLIS)
        composeRule.onNodeWithText("No workout plan yet").assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
