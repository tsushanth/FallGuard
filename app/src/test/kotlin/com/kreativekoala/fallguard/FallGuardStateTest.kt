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
    }

    @Test
    fun callingReturnsToMonitoringAfterCallStarts() {
        FallGuardState.appState.value = AppState.CALLING
        assertTrue(FallGuardState.resumeMonitoringAfterCall(callStarted = true))
        assertEquals(AppState.MONITORING, FallGuardState.appState.value)
        assertEquals("Emergency call started. Monitoring resumed.", FallGuardState.statusText.value)
    }

    @Test
    fun failedCallStillResumesButSaysNoCallWasMade() {
        FallGuardState.appState.value = AppState.CALLING
        assertTrue(FallGuardState.resumeMonitoringAfterCall(callStarted = false))
        assertEquals(AppState.MONITORING, FallGuardState.appState.value)
        assertEquals("Could not start the emergency call. Monitoring resumed.", FallGuardState.statusText.value)
    }

    @Test
    fun doesNotInterruptACountdown() {
        FallGuardState.appState.value = AppState.ALERT_COUNTDOWN
        assertFalse(FallGuardState.resumeMonitoringAfterCall(callStarted = true))
        assertEquals(AppState.ALERT_COUNTDOWN, FallGuardState.appState.value)
    }
}
