package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartDecisionsTest {
    @Test fun motion_registersOnlyWhenNotRegistered() {
        assertTrue(StartDecisions.shouldRegisterMotion(alreadyRegistered = false))
        assertFalse(StartDecisions.shouldRegisterMotion(alreadyRegistered = true))
    }

    @Test fun audio_repeatedStarts_launchOneLoop() {
        var loops = 0
        repeat(5) { if (StartDecisions.shouldStartAudio(permissionGranted = true, loopActive = loops > 0)) loops++ }
        assertEquals(1, loops)
    }

    @Test fun audio_laterStartTurnsItOn_onceMicIsAllowed() {
        assertFalse(StartDecisions.shouldStartAudio(permissionGranted = false, loopActive = false))
        assertTrue(StartDecisions.shouldStartAudio(permissionGranted = true, loopActive = false))
    }

    @Test fun notification_keepsAlertAndCallText() {
        assertEquals("alert", StartDecisions.notificationText(AppState.ALERT_COUNTDOWN, "alert"))
        assertEquals("call", StartDecisions.notificationText(AppState.CALLING, "call"))
        assertEquals(
            StartDecisions.MONITORING_NOTIFICATION,
            StartDecisions.notificationText(AppState.MONITORING, "old"),
        )
    }

    @Test fun status_clearsOnlyTheMotionFailure() {
        assertEquals(
            MonitoringPrefs.ACTIVE_STATUS,
            StartDecisions.statusAfterMotionStarted(StartDecisions.MOTION_FAILED_STATUS),
        )
        assertEquals("other", StartDecisions.statusAfterMotionStarted("other"))
    }
}
