package com.kreativekoala.fallguard

import android.content.Context

/**
 * Keeps the user's emergency contact number in app-private SharedPreferences.
 * The number stays on the device and must never be logged.
 */
class EmergencyContactStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** The saved number, or [DEFAULT_NUMBER] when nothing valid is saved. */
    fun activeNumber(): String =
        prefs.getString(KEY_NUMBER, null)?.let { normalize(it) } ?: DEFAULT_NUMBER

    /** Saves [input] if it is dialable. Returns false (and saves nothing) otherwise. */
    fun save(input: String): Boolean {
        val number = normalize(input) ?: return false
        prefs.edit().putString(KEY_NUMBER, number).apply()
        return true
    }

    companion object {
        const val DEFAULT_NUMBER = "911"
        private const val PREFS_NAME = "emergency_contact"
        private const val KEY_NUMBER = "number"
        private val SEPARATORS = Regex("[\\s().-]")

        /**
         * Returns [input] as a dialable number (digits with an optional leading '+'),
         * or null if it is blank, contains letters/other symbols, or has fewer than
         * 3 or more than 15 digits.
         */
        fun normalize(input: String): String? {
            val compact = input.trim().replace(SEPARATORS, "")
            val digits = compact.removePrefix("+")
            if (digits.isEmpty() || !digits.all { it in '0'..'9' }) return null
            if (digits.length !in 3..15) return null
            return compact
        }
    }
}
