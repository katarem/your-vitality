package com.katarem.yourvitality

import androidx.compose.ui.test.assertIsDisplayed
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

    @Test
    fun launchShowsHomeScreen() {
        composeRule.onNodeWithText("Ready to train today?").assertIsDisplayed()
        composeRule.onNodeWithText("Current streak: 0 days").assertIsDisplayed()
    }
}
