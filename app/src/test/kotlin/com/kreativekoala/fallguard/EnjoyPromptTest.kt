package com.kreativekoala.fallguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnjoyPromptTest {
    private val src = File("src/main/kotlin/com/kreativekoala/fallguard")

    @Test fun askedOnlyFromTheIdleMainScreen() {
        val callers = src.walkTopDown().filter { it.extension == "kt" }
            .filter { it.readText().contains("Enjoy.maybeShow") }.map { it.name }.toSet()
        assertEquals(setOf("MainActivity.kt"), callers)
        // Never from the alert / call / detection paths.
        for (f in listOf("FallGuardService.kt", "FallDetector.kt")) assertFalse(f, File(src, f).readText().contains("Enjoy"))
        val main = File(src, "MainActivity.kt").readText()
        val show = main.indexOf("Enjoy.maybeShow")
        val guard = main.lastIndexOf("AppState.MONITORING", show)
        assertTrue("maybeShow must sit behind a MONITORING check", guard in 0 until show)
        assertTrue("a card must be removed when an alert starts", main.contains("Enjoy.dismiss(this@MainActivity)"))
    }

    @Test fun placementIsAValidId() {
        assertTrue(Regex("[a-z0-9_]{1,40}").matches(EnjoyPrompt.PLACEMENT_HOME))
    }
}
