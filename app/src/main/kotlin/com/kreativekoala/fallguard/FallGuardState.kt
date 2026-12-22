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

    /**
     * Moves CALLING back to MONITORING once the call intent has been handed
     * off, so a later fall can trigger a new alert. No-op (returns false) in
     * any other state, so it never clobbers a fresh countdown.
     */
    fun resumeMonitoringAfterCall(callStarted: Boolean): Boolean {
        if (appState.value != AppState.CALLING) return false
        appState.value = AppState.MONITORING
        statusText.value = if (callStarted) {
            "Emergency call started. Monitoring resumed."
        } else {
            "Could not start the emergency call. Monitoring resumed."
        }
        return true
    }
}
