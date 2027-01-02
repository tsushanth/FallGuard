package com.kreativekoala.fallguard

import kotlin.math.sqrt

/**
 * Pure, sensor-agnostic fall classifier: free-fall dip followed by an impact spike
 * within a short window, then a stillness check to tell a body fall (which usually stays still)
 * from a phone that keeps moving (picked up, carried, tumbling).
 *
 * The first [settleMs] after the impact are skipped, so the bounce of a real fall does not
 * reject it. Trade-off: a dropped phone that bounces and then lies still on the floor is now
 * usually confirmed as a fall; the user can still cancel during the countdown. Missing a real
 * fall is the worse error for this app. Validate [settleMs] against real drop and fall traces.
 *
 * Feed it accelerometer magnitude samples in chronological order via [onSample].
 */
class FallDetector(
    private val freeFallThreshold: Double = 3.0, // m/s^2, gravity ~9.8 so this is a real dip
    private val impactThreshold: Double = 20.0, // m/s^2 spike
    private val freeFallWindowMs: Long = 1000,
    private val stillnessWindowMs: Long = 1500,
    private val stillnessThreshold: Double = 2.0, // stddev-ish band around gravity
    private val settleMs: Long = 700, // bounce after impact, skipped before checking stillness
) {
    private enum class State { WATCHING, FREE_FALL, IMPACT_DETECTED, CONFIRMING_STILLNESS }

    private var state = State.WATCHING
    private var freeFallAtMs: Long = 0
    private var impactAtMs: Long = 0
    private var stillnessStartMs: Long = 0
    private val stillnessSamples = mutableListOf<Double>()

    fun onSample(x: Double, y: Double, z: Double, timestampMs: Long): FallEvent? {
        val magnitude = sqrt(x * x + y * y + z * z)

        when (state) {
            State.WATCHING -> {
                if (magnitude < freeFallThreshold) {
                    state = State.FREE_FALL
                    freeFallAtMs = timestampMs
                }
            }

            State.FREE_FALL -> {
                val elapsed = timestampMs - freeFallAtMs
                if (elapsed > freeFallWindowMs) {
                    state = State.WATCHING // free fall window expired, no impact followed
                } else if (magnitude > impactThreshold) {
                    state = State.IMPACT_DETECTED
                    impactAtMs = timestampMs
                    stillnessSamples.clear()
                }
            }

            State.IMPACT_DETECTED -> {
                // Ignore the bounce; the stillness window starts at the first settled sample.
                if (timestampMs - impactAtMs >= settleMs) {
                    state = State.CONFIRMING_STILLNESS
                    stillnessStartMs = timestampMs
                    stillnessSamples.add(magnitude)
                }
            }

            State.CONFIRMING_STILLNESS -> {
                val elapsed = timestampMs - stillnessStartMs
                stillnessSamples.add(magnitude)
                if (elapsed > stillnessWindowMs) {
                    val avg = stillnessSamples.average()
                    // Never empty here: the settled sample that opened this state was added first.
                    val isStill = stillnessSamples.all { kotlin.math.abs(it - avg) < stillnessThreshold }
                    state = State.WATCHING
                    return if (isStill) FallEvent.FallConfirmed else FallEvent.FalsePositiveRejected
                }
            }
        }
        return null
    }

    fun reset() {
        state = State.WATCHING
        stillnessSamples.clear()
    }
}

sealed class FallEvent {
    data object FallConfirmed : FallEvent()
    data object FalsePositiveRejected : FallEvent()
}
