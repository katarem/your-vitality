package com.katarem.yourvitality.domain.activity

import kotlin.test.Test
import kotlin.test.assertEquals

class StepCounterReadingTest {
    @Test
    fun theFirstReadingOnlySetsTheBaseline() {
        assertEquals(0, StepCounterReading(counter = 12_000, bootCount = 3).stepsSince(null))
    }

    @Test
    fun stepsAreTheDifferenceWithThePreviousReadingOfTheSameBoot() {
        val previous = StepCounterReading(counter = 12_000, bootCount = 3)

        assertEquals(1_500, StepCounterReading(counter = 13_500, bootCount = 3).stepsSince(previous))
    }

    @Test
    fun afterARebootTheWholeNewCounterIsCounted() {
        val beforeReboot = StepCounterReading(counter = 12_000, bootCount = 3)

        // The new counter already passed the old one: only the boot count shows the reboot.
        assertEquals(15_000, StepCounterReading(counter = 15_000, bootCount = 4).stepsSince(beforeReboot))
        assertEquals(800, StepCounterReading(counter = 800, bootCount = 4).stepsSince(beforeReboot))
    }

    @Test
    fun aCounterThatWentDownIsTreatedAsAReboot() {
        val previous = StepCounterReading(counter = 12_000, bootCount = 0)

        assertEquals(300, StepCounterReading(counter = 300, bootCount = 0).stepsSince(previous))
    }
}
