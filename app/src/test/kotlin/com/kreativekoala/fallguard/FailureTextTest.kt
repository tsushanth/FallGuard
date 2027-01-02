package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FailureTextTest {
    @Test
    fun keepsOnlyTheExceptionClassName() {
        val t = IllegalStateException("No Activity found to handle Intent { act=android.intent.action.CALL dat=tel:+15551234567 }")
        val msg = FailureText.of("Emergency call could not start", t)
        assertEquals("Emergency call could not start: IllegalStateException", msg)
        assertFalse(msg.contains("5551234567"))
        assertFalse(msg.contains("tel:"))
    }
}
