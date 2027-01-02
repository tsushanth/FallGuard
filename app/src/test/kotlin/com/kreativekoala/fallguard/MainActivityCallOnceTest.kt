package com.kreativekoala.fallguard

import android.Manifest
import android.app.Application
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A fall alert opens MainActivity with EXTRA_TRIGGER_CALL. The call must be placed once per alert,
 * even when the activity is recreated (rotation) or the app is reopened from Recents.
 *
 * No real call is ever placed: under Robolectric startActivity only records the Intent, and this test
 * counts the recorded tel: intents.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MainActivityCallOnceTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.POST_NOTIFICATIONS,
        )
        FallGuardState.appState.value = AppState.CALLING
        drainCallIntents()
    }

    @After
    fun tearDown() {
        FallGuardState.appState.value = AppState.MONITORING
        FallGuardState.lastEmergencyCallAt = 0L
    }

    private fun alertIntent(): Intent =
        Intent(app, MainActivity::class.java).putExtra(MainActivity.EXTRA_TRIGGER_CALL, true)

    /** Returns how many call/dial intents were started since the last drain. */
    private fun drainCallIntents(): Int {
        var calls = 0
        while (true) {
            val next = shadowOf(app).nextStartedActivity ?: break
            val isCall = next.action == Intent.ACTION_CALL || next.action == Intent.ACTION_DIAL
            if (isCall && next.data?.scheme == "tel") calls++
        }
        return calls
    }

    @Test
    fun rotationDuringAlertDoesNotPlaceASecondCall() {
        ActivityScenario.launch<MainActivity>(alertIntent()).use { scenario ->
            assertEquals("alert launch places the call once", 1, drainCallIntents())
            scenario.recreate()
            scenario.recreate()
            assertEquals("recreating the activity must not call again", 0, drainCallIntents())
        }
    }

    @Test
    fun newIntentCallsOnceAndSurvivesRecreate() {
        val controller = Robolectric.buildActivity(MainActivity::class.java, Intent(app, MainActivity::class.java)).setup()
        try {
            assertEquals(0, drainCallIntents())
            controller.newIntent(alertIntent())
            assertEquals("onNewIntent alert places the call once", 1, drainCallIntents())
            controller.recreate()
            assertEquals("recreating after onNewIntent must not call again", 0, drainCallIntents())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun reopeningFromRecentsDoesNotCall() {
        val fromRecents = alertIntent().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        ActivityScenario.launch<MainActivity>(fromRecents).use {
            assertEquals(0, drainCallIntents())
        }
    }

    @Test
    fun normalLaunchDoesNotCall() {
        FallGuardState.appState.value = AppState.MONITORING
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use {
            assertEquals(0, drainCallIntents())
        }
    }
}
