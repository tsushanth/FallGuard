package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Test

class CountdownStoreTest {

    @Test
    fun keepsSupportedLengths() {
        assertEquals(15, CountdownStore.sanitize(15))
        assertEquals(30, CountdownStore.sanitize(30))
        assertEquals(60, CountdownStore.sanitize(60))
    }

    @Test
    fun missingValueFallsBackTo15() {
        assertEquals(15, CountdownStore.sanitize(null))
    }

    @Test
    fun invalidValuesFallBackTo15() {
        assertEquals(15, CountdownStore.sanitize(0))
        assertEquals(15, CountdownStore.sanitize(-30))
        assertEquals(15, CountdownStore.sanitize(5))
        assertEquals(15, CountdownStore.sanitize(45))
        assertEquals(15, CountdownStore.sanitize(3600))
    }
}
