package com.kreativekoala.fallguard

/**
 * What a service start still has to do. The service is started every time the main screen is created, so a
 * start often reaches a service that is already monitoring. Pure, so it is unit-tested.
 */
object StartDecisions {
    const val MONITORING_NOTIFICATION = "Monitoring for falls"
    const val MOTION_FAILED_STATUS = "Couldn't start motion detection. Turn monitoring off and on to try again."

    /** Android returns false for a listener that is already registered, which would look like a failure. */
    fun shouldRegisterMotion(alreadyRegistered: Boolean): Boolean = !alreadyRegistered

    /** One microphone loop at most; a later start can still turn sound detection on, or retry it after it stopped. */
    fun shouldStartAudio(permissionGranted: Boolean, loopActive: Boolean): Boolean = permissionGranted && !loopActive

    /** A start during an alert or call keeps that notification's text. */
    fun notificationText(state: AppState, current: String): String =
        if (state == AppState.MONITORING) MONITORING_NOTIFICATION else current

    /** Once motion detection works, an earlier failure message is no longer true. Other messages stay. */
    fun statusAfterMotionStarted(current: String): String =
        if (current == MOTION_FAILED_STATUS) MonitoringPrefs.ACTIVE_STATUS else current
}
