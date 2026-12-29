package com.kreativekoala.fallguard

/**
 * What the home screen says when a tap cannot reach the monitoring service (tap audit 2026-12-29).
 * Pure, so it is unit-tested. Null means the tap can go ahead.
 */
object TapGuards {
    const val TEST_NEEDS_MONITORING =
        "Monitoring isn't running, so the test alert can't start. Turn monitoring off and on, or reopen FallGuard."
    const val TEST_BUSY = "An alert or call is already in progress. Try the test again when it's finished."
    const val CANCELLED_WITHOUT_SERVICE = "Alert cancelled. No call will be made."

    fun testAlertProblem(serviceRunning: Boolean, state: AppState): String? = when {
        !serviceRunning -> TEST_NEEDS_MONITORING
        state != AppState.MONITORING -> TEST_BUSY
        else -> null
    }
}
