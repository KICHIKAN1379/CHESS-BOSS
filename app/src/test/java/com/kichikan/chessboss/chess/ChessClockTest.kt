package com.kichikan.chessboss.chess

import org.junit.Assert.*
import org.junit.Test

class ChessClockTest {
    @Test fun elapsedTimeDecreasesOnlyActivePlayersClock() {
        val clock = ChessClock(initialMillis = 60_000)
        clock.start(Side.WHITE)
        clock.advance(5_000)
        assertEquals(55_000L, clock.remaining(Side.WHITE))
        assertEquals(60_000L, clock.remaining(Side.BLACK))
    }

    @Test fun switchingTurnChangesClockOwner() {
        val clock = ChessClock(initialMillis = 60_000)
        clock.start(Side.WHITE)
        clock.advance(4_000)
        clock.switchTurn(Side.BLACK)
        clock.advance(7_000)
        assertEquals(56_000L, clock.remaining(Side.WHITE))
        assertEquals(53_000L, clock.remaining(Side.BLACK))
    }

    @Test fun clockFlagsAtZeroAndNeverBecomesNegative() {
        val clock = ChessClock(initialMillis = 2_000)
        clock.start(Side.WHITE)
        clock.advance(3_500)
        assertEquals(0L, clock.remaining(Side.WHITE))
        assertEquals(Side.WHITE, clock.flaggedSide)
        assertFalse(clock.isRunning)
    }

    @Test fun pauseStopsCountdown() {
        val clock = ChessClock(initialMillis = 10_000)
        clock.start(Side.WHITE)
        clock.pause()
        clock.advance(3_000)
        assertEquals(10_000L, clock.remaining(Side.WHITE))
    }
}
