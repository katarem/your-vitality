package com.katarem.yourvitality.ui.home

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeViewModelTest {
    @Test
    fun initialStateHasNoStreak() =
        runTest {
            val viewModel = HomeViewModel()

            viewModel.state.test {
                assertEquals(HomeUiState(streakDays = 0), awaitItem())
            }
        }
}
