package com.katarem.yourvitality.domain.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseVersionCodeTest {
    @Test
    fun mapsSemVerLikeTheReleaseBuild() {
        assertEquals(1_001_000L, ReleaseVersionCode.of("1.1.0"))
        assertEquals(12_034_005L, ReleaseVersionCode.of("v12.34.5"))
    }

    @Test
    fun rejectsAnythingButAPlainVersion() {
        assertNull(ReleaseVersionCode.of("debug-pr-4"))
        assertNull(ReleaseVersionCode.of("1.2"))
        assertNull(ReleaseVersionCode.of("1.2.3-beta.1"))
        assertNull(ReleaseVersionCode.of("1.1000.0"))
    }
}
