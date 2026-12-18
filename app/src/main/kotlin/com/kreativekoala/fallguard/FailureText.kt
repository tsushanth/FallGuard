package com.kreativekoala.fallguard

/**
 * Builds a failure-report message from a fixed description and the exception's class name only.
 * Used where an exception message could carry user data (an Intent with the contact's tel: URI).
 */
object FailureText {
    fun of(what: String, t: Throwable): String = "$what: ${t.javaClass.simpleName}"
}
