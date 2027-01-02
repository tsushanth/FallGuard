package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Test

/** Synthetic 50 Hz traces; each value is the acceleration magnitude in m/s^2. */
class FallDetectorTest {
    private val rest = 9.8

    /** Feeds [durationMs] of samples from [magnitudeAt] (ms since trace start) and returns all events. */
    private fun run(durationMs: Long, magnitudeAt: (Long) -> Double): List<FallEvent> {
        val detector = FallDetector()
        return (0L..durationMs step 20).mapNotNull { detector.onSample(0.0, 0.0, magnitudeAt(it), 10_000 + it) }
    }

    /** Alternates well outside the 2 m/s^2 stillness band. */
    private fun moving(t: Long) = if (t / 20 % 2 == 0L) 15.0 else 5.0

    /** Free fall until 300 ms, impact at 300 ms, then movement until [movingUntilMs], then rest. */
    private fun fall(t: Long, movingUntilMs: Long) = when {
        t < 300 -> 1.0
        t == 300L -> 30.0
        t <= movingUntilMs -> moving(t)
        else -> rest
    }

    @Test fun fallWithBounceThenRest_isConfirmed() {
        assertEquals(listOf(FallEvent.FallConfirmed), run(4000) { fall(it, movingUntilMs = 700) })
    }

    @Test fun continuedMovementAfterImpact_isRejected() {
        assertEquals(listOf(FallEvent.FalsePositiveRejected), run(4000) { fall(it, movingUntilMs = 4000) })
    }

    /** Impact at 300 ms + 700 ms settle: the stillness window opens at 1000 ms. */
    @Test fun movementEndingJustBeforeSettleEnds_isConfirmed() {
        assertEquals(listOf(FallEvent.FallConfirmed), run(4000) { fall(it, movingUntilMs = 980) })
    }

    @Test fun movementContinuingJustPastSettle_isRejected() {
        assertEquals(listOf(FallEvent.FalsePositiveRejected), run(4000) { fall(it, movingUntilMs = 1100) })
    }

    @Test fun freeFallWithoutImpact_returnsNoEvent() {
        assertEquals(emptyList<FallEvent>(), run(4000) { if (it < 300) 1.0 else rest })
    }

    @Test fun impactAfterFreeFallWindow_returnsNoEvent() {
        assertEquals(emptyList<FallEvent>(), run(4000) { if (it < 300) 1.0 else if (it == 1100L) 30.0 else rest })
    }
}
