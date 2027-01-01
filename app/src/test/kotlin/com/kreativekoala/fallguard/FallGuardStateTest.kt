package com.kreativekoala.fallguard

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FallGuardStateTest {

    @After
    fun resetState() {
        FallGuardState.appState.value = AppState.MONITORING
        FallGuardState.lastEmergencyCallAt = 0L
    }

    @Test
    fun callingReturnsToMonitoringAfterCallStarts() {
        FallGuardState.appState.value = AppState.CALLING
        assertTrue(FallGuardState.resumeMonitoringAfterCall(callStarted = true, now = 1_000L))
        assertEquals(AppState.MONITORING, FallGuardState.appState.value)
        assertEquals(FallGuardState.CALL_STARTED_STATUS, FallGuardState.statusText.value)
        assertEquals(1_000L, FallGuardState.lastEmergencyCallAt)
    }

    @Test
    fun failedCallStillResumesAndStillTellsThePersonToCall() {
        FallGuardState.appState.value = AppState.CALLING
        assertTrue(FallGuardState.resumeMonitoringAfterCall(callStarted = false, now = 1_000L))
        assertEquals(AppState.MONITORING, FallGuardState.appState.value)
        assertTrue(FallGuardState.statusText.value.contains("Call your contact yourself"))
        assertEquals(0L, FallGuardState.lastEmergencyCallAt)
    }

    @Test
    fun doesNotInterruptACountdown() {
        FallGuardState.appState.value = AppState.ALERT_COUNTDOWN
        assertFalse(FallGuardState.resumeMonitoringAfterCall(callStarted = true))
        assertEquals(AppState.ALERT_COUNTDOWN, FallGuardState.appState.value)
    }

    @Test
    fun doesNothingWhenAlreadyMonitoring() {
        FallGuardState.appState.value = AppState.MONITORING
        FallGuardState.statusText.value = "before"
        assertFalse(FallGuardState.resumeMonitoringAfterCall(callStarted = true))
        assertEquals("before", FallGuardState.statusText.value)
        assertEquals(0L, FallGuardState.lastEmergencyCallAt)
    }

    @Test
    fun aSecondFallCanStartANewAlertAfterTheCall() {
        // Full cycle: countdown -> calling -> resumed; triggerAlert only starts from MONITORING.
        FallGuardState.appState.value = AppState.CALLING
        FallGuardState.resumeMonitoringAfterCall(callStarted = true, now = 0L)
        assertEquals(AppState.MONITORING, FallGuardState.appState.value)
        assertFalse(FallGuardState.holdAlertForEmergencyCall(inCall = false, now = 1L))
    }

    @Test
    fun alertWaitsOnlyWhileStillOnTheEmergencyCall() {
        FallGuardState.appState.value = AppState.CALLING
        FallGuardState.resumeMonitoringAfterCall(callStarted = true, now = 10_000L)
        assertTrue(FallGuardState.holdAlertForEmergencyCall(inCall = true, now = 20_000L))
        assertFalse(FallGuardState.holdAlertForEmergencyCall(inCall = false, now = 20_000L))
        val afterHold = 10_000L + FallGuardState.EMERGENCY_CALL_HOLD_MS
        assertFalse(FallGuardState.holdAlertForEmergencyCall(inCall = true, now = afterHold))
    }

    @Test
    fun noHoldWithoutAnEmergencyCall() {
        assertFalse(FallGuardState.holdAlertForEmergencyCall(inCall = true, now = 5_000L))
        FallGuardState.appState.value = AppState.CALLING
        FallGuardState.resumeMonitoringAfterCall(callStarted = false, now = 5_000L)
        assertFalse(FallGuardState.holdAlertForEmergencyCall(inCall = true, now = 6_000L))
    }
}
