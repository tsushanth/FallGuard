package com.kreativekoala.fallguard

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class AppState { MONITORING, ALERT_COUNTDOWN, CALLING }

/**
 * In-process shared state between FallGuardService (which owns detection,
 * including while backgrounded) and MainActivity (which just observes and
 * renders it). Same process, so a StateFlow singleton is simpler than
 * binder/AIDL for this MVP.
 */
object FallGuardState {
    val appState = MutableStateFlow(AppState.MONITORING)
    val statusText = MutableStateFlow("Monitoring (motion + sound)")

    // Set by the Activity once permissions are granted; the Service reads it
    // to decide whether audio-based detection is active.
    var audioPermissionGranted = false

    /** When FallGuard last handed off a real emergency call (ms), 0 when it has not. */
    @Volatile
    var lastEmergencyCallAt = 0L

    /**
     * Claims the CALLING state for a call the person confirmed themselves, so
     * [resumeMonitoringAfterCall] then records it like an alert's call. Returns
     * false during a countdown, which has its own call and Cancel button.
     * Atomic because the sound detector can start an alert from another thread.
     */
    fun beginManualCall(): Boolean =
        appState.value == AppState.CALLING || appState.compareAndSet(AppState.MONITORING, AppState.CALLING)

    /**
     * Moves CALLING back to MONITORING once the call intent has been handed
     * off, so a later fall can trigger a new alert. No-op (returns false) in
     * any other state, so it never clobbers a fresh countdown. It runs only
     * after the call was started (or failed to start), so it never stops,
     * delays or cancels the call itself.
     */
    fun resumeMonitoringAfterCall(
        callStarted: Boolean,
        now: Long = System.currentTimeMillis(),
        monitoringPaused: Boolean = false,
    ): Boolean {
        if (appState.value != AppState.CALLING) return false
        if (callStarted) lastEmergencyCallAt = now
        appState.value = AppState.MONITORING
        statusText.value = when {
            monitoringPaused -> if (callStarted) CALL_STARTED_PAUSED_STATUS else CALL_FAILED_PAUSED_STATUS
            else -> if (callStarted) CALL_STARTED_STATUS else CALL_FAILED_STATUS
        }
        return true
    }

    /**
     * True when a new alert should wait because the phone is still on a call
     * that started within [EMERGENCY_CALL_HOLD_MS] of an emergency call FallGuard
     * placed: a new countdown would end in a second call that interrupts the
     * one with the emergency contact. Off a call, alerts work as normal.
     */
    fun holdAlertForEmergencyCall(inCall: Boolean, now: Long): Boolean {
        val since = lastEmergencyCallAt
        return inCall && since != 0L && now >= since && now - since < EMERGENCY_CALL_HOLD_MS
    }

    const val EMERGENCY_CALL_HOLD_MS = 30 * 60 * 1000L
    const val CALL_STARTED_STATUS = "Emergency call started. Monitoring resumed."
    const val CALL_FAILED_STATUS = "Could not place the emergency call. Call your contact yourself. Monitoring resumed."
    const val CALL_STARTED_PAUSED_STATUS = "Emergency call started. Fall monitoring is still paused."
    const val CALL_FAILED_PAUSED_STATUS =
        "Could not place the emergency call. Call your contact yourself. Fall monitoring is still paused."
}
