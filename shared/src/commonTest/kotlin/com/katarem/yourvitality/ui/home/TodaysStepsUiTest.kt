package com.katarem.yourvitality.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals

class TodaysStepsUiTest {
    @Test
    fun progressIsTheShareOfTheGoalReachedCappedAtTheGoal() {
        assertEquals(0f, TodaysStepsUi.Counting(steps = 0, goal = 8_000).progress)
        assertEquals(0.5f, TodaysStepsUi.Counting(steps = 4_000, goal = 8_000).progress)
        assertEquals(1f, TodaysStepsUi.Counting(steps = 8_000, goal = 8_000).progress)
        assertEquals(1f, TodaysStepsUi.Counting(steps = 12_000, goal = 8_000).progress)
    }
}
