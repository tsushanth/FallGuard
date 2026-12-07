package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EmergencyContactStoreTest {

    @Test
    fun acceptsFormattedNumbers() {
        assertEquals("911", EmergencyContactStore.normalize("911"))
        assertEquals("5551234567", EmergencyContactStore.normalize(" (555) 123-4567 "))
        assertEquals("+445551234567", EmergencyContactStore.normalize("+44 555.123.4567"))
    }

    @Test
    fun rejectsBlankInput() {
        assertNull(EmergencyContactStore.normalize(""))
        assertNull(EmergencyContactStore.normalize("   "))
        assertNull(EmergencyContactStore.normalize("+"))
    }

    @Test
    fun rejectsLettersAndSymbols() {
        assertNull(EmergencyContactStore.normalize("mom"))
        assertNull(EmergencyContactStore.normalize("555-CALL-NOW"))
        assertNull(EmergencyContactStore.normalize("555*123#"))
        assertNull(EmergencyContactStore.normalize("555+1234"))
    }

    @Test
    fun rejectsTooShortOrTooLong() {
        assertNull(EmergencyContactStore.normalize("12"))
        assertNull(EmergencyContactStore.normalize("1234567890123456"))
    }
}
