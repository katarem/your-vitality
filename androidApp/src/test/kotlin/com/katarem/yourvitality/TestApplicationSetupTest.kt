package com.katarem.yourvitality

import com.katarem.yourvitality.platform.TimeZoneProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.time.Clock

/** Guards the Robolectric test infrastructure: the test application and its Koin overrides are in place. */
@RunWith(RobolectricTestRunner::class)
class TestApplicationSetupTest {
    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun robolectricUsesTestApplicationWithFixedClockAndTimeZone() {
        val application = RuntimeEnvironment.getApplication()
        assertTrue(application is TestYourVitalityApplication)

        val koin = GlobalContext.get()
        assertEquals(TestYourVitalityApplication.FIXED_NOW, koin.get<Clock>().now())
        assertEquals(TestYourVitalityApplication.FIXED_TIME_ZONE, koin.get<TimeZoneProvider>().current())
    }
}
