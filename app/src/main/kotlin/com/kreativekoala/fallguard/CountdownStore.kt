package com.kreativekoala.fallguard

import android.content.Context

/** Keeps the cancel-countdown length (seconds) in app-private SharedPreferences. */
class CountdownStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** The saved length, or [DEFAULT_SECONDS] when nothing valid is saved. */
    fun seconds(): Int =
        sanitize(if (prefs.contains(KEY_SECONDS)) prefs.getInt(KEY_SECONDS, DEFAULT_SECONDS) else null)

    /** Saves [seconds] if it is one of [OPTIONS]. Returns false (and saves nothing) otherwise. */
    fun save(seconds: Int): Boolean {
        if (seconds !in OPTIONS) return false
        prefs.edit().putInt(KEY_SECONDS, seconds).apply()
        return true
    }

    companion object {
        const val DEFAULT_SECONDS = 15
        val OPTIONS = listOf(15, 30, 60)
        private const val PREFS_NAME = "countdown"
        private const val KEY_SECONDS = "seconds"

        /** Returns [stored] if it is one of [OPTIONS], otherwise [DEFAULT_SECONDS]. */
        fun sanitize(stored: Int?): Int = stored?.takeIf { it in OPTIONS } ?: DEFAULT_SECONDS
    }
}
