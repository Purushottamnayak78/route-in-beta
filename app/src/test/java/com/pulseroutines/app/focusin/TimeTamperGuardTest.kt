package com.pulseroutines.app.focusin

import com.pulseroutines.app.focusin.domain.TimeAnchor
import com.pulseroutines.app.focusin.domain.TimeTamperGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeTamperGuardTest {

    private val anchor = TimeAnchor(
        anchorWallMillis = 1_000_000_000L,
        anchorElapsedMillis = 500_000L,
        anchorBootCount = 12,
        lockedUntilWallMillis = 1_043_200_000L // +12h
    )

    @Test
    fun forwardClockJump_usesMonotonicExpectedTime() {
        val elapsedNow = 560_000L // +60s elapsed
        val tamperedWall = anchor.anchorWallMillis + 14 * 3_600_000L // jumped forward 14h

        assertTrue(TimeTamperGuard.isClockTampered(tamperedWall, elapsedNow, 12, anchor))
        assertEquals(
            anchor.anchorWallMillis + 60_000L,
            TimeTamperGuard.effectiveNowMillis(tamperedWall, elapsedNow, 12, anchor)
        )
    }

    @Test
    fun backwardClockJump_usesMonotonicExpectedTime() {
        val elapsedNow = 620_000L // +120s elapsed
        val tamperedWall = anchor.anchorWallMillis - 3 * 3_600_000L // rolled back 3h

        assertTrue(TimeTamperGuard.isClockTampered(tamperedWall, elapsedNow, 12, anchor))
        assertEquals(
            anchor.anchorWallMillis + 120_000L,
            TimeTamperGuard.effectiveNowMillis(tamperedWall, elapsedNow, 12, anchor)
        )
    }

    @Test
    fun normalWallTimeWithinTolerance_notFlagged() {
        val elapsedNow = 620_000L
        val normalWall = anchor.anchorWallMillis + 125_000L // 5s drift

        assertFalse(TimeTamperGuard.isClockTampered(normalWall, elapsedNow, 12, anchor))
        assertEquals(normalWall, TimeTamperGuard.effectiveNowMillis(normalWall, elapsedNow, 12, anchor))
    }

    @Test
    fun rebootWithBackwardClock_clampsToAnchorWallTime() {
        val rolledBackWall = anchor.anchorWallMillis - 2 * 3_600_000L
        assertTrue(TimeTamperGuard.isClockTampered(rolledBackWall, 10_000L, 13, anchor))
        assertEquals(
            anchor.anchorWallMillis,
            TimeTamperGuard.effectiveNowMillis(rolledBackWall, 10_000L, 13, anchor)
        )
    }
}
