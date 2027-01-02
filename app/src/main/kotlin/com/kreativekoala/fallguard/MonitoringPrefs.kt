package com.kreativekoala.fallguard

import android.content.Context
import android.content.SharedPreferences

/** Remembers whether the user has paused fall monitoring, across app restarts. */
class MonitoringPrefs(private val prefs: SharedPreferences) {

    constructor(context: Context) :
        this(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

    fun isPaused(): Boolean = prefs.getBoolean(KEY_PAUSED, false)

    fun setPaused(paused: Boolean) {
        prefs.edit().putBoolean(KEY_PAUSED, paused).apply()
    }

    companion object {
        private const val PREFS_NAME = "monitoring"
        private const val KEY_PAUSED = "monitoring_paused"
        const val PAUSED_STATUS = "Monitoring paused. Falls will NOT be detected until you turn monitoring back on."
        const val ACTIVE_STATUS = "Monitoring (motion + sound)"
    }
}
