package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tap audit 2026-12-29: "Test alert" used to do nothing without a running service or during an alert. */
class TapGuardsTest {
    @Test fun testAlert_withoutService_explains() {
        assertEquals(TapGuards.TEST_NEEDS_MONITORING, TapGuards.testAlertProblem(serviceRunning = false, state = AppState.MONITORING))
    }

    @Test fun testAlert_duringAlertOrCall_explains() {
        assertEquals(TapGuards.TEST_BUSY, TapGuards.testAlertProblem(true, AppState.ALERT_COUNTDOWN))
        assertEquals(TapGuards.TEST_BUSY, TapGuards.testAlertProblem(true, AppState.CALLING))
    }

    @Test fun testAlert_whileMonitoring_runs() {
        assertNull(TapGuards.testAlertProblem(true, AppState.MONITORING))
    }
}
