package com.kreativekoala.fallguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kreativekoala.enjoy.Enjoy
import com.kreativekoala.whatsnew.WhatsNew
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TRIGGER_CALL = "trigger_call"
    }

    private val contactStore by lazy { EmergencyContactStore(this) }
    private val countdownStore by lazy { CountdownStore(this) }

    // Two permissions gate real functionality: CALL_PHONE (to actually dial,
    // not just open the dialer) and RECORD_AUDIO (for the loud-sound/shout
    // detection path). POST_NOTIFICATIONS is required on API 33+ for the
    // foreground-service notification to actually show.
    private val requestPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // Ask the system: the result only lists permissions that were still missing, not a mic allowed earlier.
            FallGuardState.audioPermissionGranted =
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!monitoringPrefs.isPaused()) startMonitoringService()
        }

    private val monitoringPrefs by lazy { MonitoringPrefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Only a fresh launch may dial. On a rotation or other recreation (savedInstanceState != null)
        // the same intent comes back with the extra still set, and dialing again would place a second call.
        if (savedInstanceState == null) consumeTriggerCall(intent)

        if (monitoringPrefs.isPaused()) {
            FallGuardState.statusText.value = MonitoringPrefs.PAUSED_STATUS
        }
        ensurePermissionsThenStart()

        // maybeShow loads async, so a card can land after an alert has started: drop it as soon as it appears.
        WhatsNew.setEventListener { name, _ ->
            if (name == "whatsnew_shown" && FallGuardState.appState.value != AppState.MONITORING) WhatsNew.dismiss(this)
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val appState by FallGuardState.appState.collectAsStateWithLifecycle()
                    val statusText by FallGuardState.statusText.collectAsStateWithLifecycle()
                    var activeContact by remember { mutableStateOf(contactStore.activeNumber()) }
                    var countdownSeconds by remember { mutableStateOf(countdownStore.seconds()) }
                    var monitoringOn by remember { mutableStateOf(!monitoringPrefs.isPaused()) }
                    // Update/what's-new card: only while idle (MONITORING). Never during a fall alert countdown or a call:
                    // the moment an alert starts, any showing card is removed (a late one is caught by the listener in onCreate).
                    LaunchedEffect(appState) {
                        if (appState == AppState.MONITORING) {
                            delay(1500)
                            WhatsNew.maybeShow(this@MainActivity)
                            // "Enjoying FallGuard?": same idle moment, a little later. Never in a session where the
                            // WhatsNew card showed (the module checks), never during an alert or call.
                            if (monitoringPrefs.isPaused()) return@LaunchedEffect
                            EnjoyPrompt.recordMonitoringDay(this@MainActivity)
                            delay(EnjoyPrompt.SHOW_DELAY_MS)
                            if (FallGuardState.appState.value == AppState.MONITORING) {
                                Enjoy.maybeShow(this@MainActivity, EnjoyPrompt.PLACEMENT_HOME)
                            }
                        } else {
                            WhatsNew.dismiss(this@MainActivity)
                            Enjoy.dismiss(this@MainActivity)
                        }
                    }
                    FallGuardScreen(
                        state = appState,
                        statusText = statusText,
                        activeContact = activeContact,
                        countdownSeconds = countdownSeconds,
                        onSelectCountdown = { s ->
                            if (countdownStore.save(s)) countdownSeconds = countdownStore.seconds()
                        },
                        monitoringOn = monitoringOn,
                        onMonitoringChange = { on ->
                            setMonitoring(on)
                            monitoringOn = on
                        },
                        onSaveContact = { input ->
                            contactStore.save(input).also { ok ->
                                if (ok) activeContact = contactStore.activeNumber()
                            }
                        },
                        onCancelAlert = { cancelAlert() },
                        onSimulateFall = { simulateFall() },
                        onCallNow = { if (FallGuardState.beginManualCall()) dialEmergencyContact() },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeTriggerCall(intent)
        // Keep getIntent() current, with the extra already removed, so nothing reads the old call request later.
        setIntent(intent)
    }

    /**
     * Dials once per call request: removes [EXTRA_TRIGGER_CALL] from [intent] before dialing, so a later
     * read of the same intent (recreation, onResume, etc.) cannot place the call again. An intent relaunched
     * from Recents still carries the extra from the original alert: that is the person reopening the app,
     * not a new alert, so it never dials.
     */
    private fun consumeTriggerCall(intent: Intent?) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_TRIGGER_CALL, false)) return
        intent.removeExtra(EXTRA_TRIGGER_CALL)
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        dialEmergencyContact()
    }

    override fun onDestroy() {
        WhatsNew.setEventListener(null)
        super.onDestroy()
    }

    private fun ensurePermissionsThenStart() {
        val needed = mutableListOf(Manifest.permission.CALL_PHONE, Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            FallGuardState.audioPermissionGranted = true
            if (!monitoringPrefs.isPaused()) startMonitoringService()
        } else {
            requestPermissions.launch(missing.toTypedArray())
        }
    }

    private fun startMonitoringService() {
        try {
            ContextCompat.startForegroundService(this, Intent(this, FallGuardService::class.java))
        } catch (t: Exception) {
            // e.g. ForegroundServiceStartNotAllowedException / SecurityException: falls are not being watched.
            FailureReporter.failure("Start monitoring", t)
            FallGuardState.statusText.value = "Could not start fall monitoring. Reopen FallGuard to try again."
        }
    }

    private fun setMonitoring(on: Boolean) {
        monitoringPrefs.setPaused(!on)
        if (on) {
            FallGuardState.appState.value = AppState.MONITORING
            FallGuardState.statusText.value = MonitoringPrefs.ACTIVE_STATUS
            startMonitoringService()
        } else {
            // Stopping the foreground service also removes its notification.
            stopService(Intent(this, FallGuardService::class.java))
            FallGuardState.statusText.value = MonitoringPrefs.PAUSED_STATUS
        }
    }

    private fun cancelAlert() {
        val service = FallGuardService.instance
        if (service != null) {
            service.cancelAlertFromActivity()
            return
        }
        // The service is gone (killed by the system), so no countdown is running and no call will be made. The Cancel button
        // used to do nothing here and stay on screen for good: clear the alert and restart monitoring.
        FailureReporter.failure("Cancel alert", message = "service not running during alert")
        FallGuardState.appState.value = AppState.MONITORING
        FallGuardState.statusText.value = TapGuards.CANCELLED_WITHOUT_SERVICE
        if (!monitoringPrefs.isPaused()) startMonitoringService()
    }

    private fun simulateFall() {
        val service = FallGuardService.instance
        val problem = TapGuards.testAlertProblem(service != null, FallGuardState.appState.value)
        if (problem != null || service == null) {
            // Tapping Test used to do nothing when the service was not running or an alert was already on.
            FallGuardState.statusText.value = problem ?: TapGuards.TEST_NEEDS_MONITORING
            return
        }
        service.simulateFall()
    }

    private fun dialEmergencyContact() {
        val action = if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            == PackageManager.PERMISSION_GRANTED
        ) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val uri = Uri.parse("tel:${contactStore.activeNumber()}")
        var callStarted = true
        try {
            startActivity(Intent(action, uri))
        } catch (t: Exception) {
            // The exception text can contain the Intent (and so the contact's number): send the type only.
            FailureReporter.failure(
                "Emergency call",
                message = FailureText.of("Emergency call could not start", t),
                context = mapOf("action" to if (action == Intent.ACTION_CALL) "call" else "dial"),
            )
            if (action == Intent.ACTION_CALL) {
                // Fall back to opening the dialer with the number filled in.
                try {
                    startActivity(Intent(Intent.ACTION_DIAL, uri))
                } catch (t2: Exception) {
                    FailureReporter.failure(
                        "Emergency call",
                        message = FailureText.of("Dialer fallback could not start", t2),
                        context = mapOf("action" to "dial"),
                    )
                    callStarted = false
                    FallGuardState.statusText.value = "Could not place the emergency call. Call your contact yourself."
                }
            } else {
                callStarted = false
                FallGuardState.statusText.value = "Could not place the emergency call. Call your contact yourself."
            }
        }
        val service = FallGuardService.instance
        if (service != null) {
            service.resumeMonitoringAfterCall(callStarted)
        } else {
            val paused = monitoringPrefs.isPaused()
            // Not paused means the service was killed: bring monitoring back, as cancelAlert() does.
            if (FallGuardState.resumeMonitoringAfterCall(callStarted, monitoringPaused = paused) && !paused) {
                startMonitoringService()
            }
        }
    }
}

// FilterChip is @ExperimentalMaterial3Api in the Material3 version from our Compose BOM.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FallGuardScreen(
    state: AppState,
    statusText: String,
    activeContact: String,
    countdownSeconds: Int,
    onSelectCountdown: (Int) -> Unit,
    monitoringOn: Boolean,
    onMonitoringChange: (Boolean) -> Unit,
    onSaveContact: (String) -> Boolean,
    onCancelAlert: () -> Unit,
    onSimulateFall: () -> Unit,
    onCallNow: () -> Unit,
) {
    var contactInput by remember { mutableStateOf(activeContact) }
    var contactError by remember { mutableStateOf(false) }
    Column(
        // Scrolls so the call button does not push the settings off small screens.
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("FallGuard", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        Text(statusText, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))

        if (state == AppState.ALERT_COUNTDOWN) {
            Button(onClick = onCancelAlert) { Text("I'm OK — Cancel") }
        } else {
            CallForHelpButton(activeContact, onCallNow)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fall monitoring on", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(12.dp))
                Switch(checked = monitoringOn, onCheckedChange = onMonitoringChange)
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onSimulateFall, enabled = monitoringOn) { Text("Test alert (no call)") }
        }

        Spacer(Modifier.height(32.dp))
        Text("Alert calls: $activeContact", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = contactInput,
            onValueChange = { contactInput = it; contactError = false },
            label = { Text("Emergency contact number") },
            singleLine = true,
            isError = contactError,
            supportingText = if (contactError) {
                { Text("Enter a valid phone number (digits only, optional leading +)") }
            } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
        Button(onClick = { contactError = !onSaveContact(contactInput) }) { Text("Save contact") }

        Spacer(Modifier.height(24.dp))
        Text("Time to cancel before calling", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CountdownStore.OPTIONS.forEach { s ->
                FilterChip(
                    selected = s == countdownSeconds,
                    onClick = { onSelectCountdown(s) },
                    label = { Text("${s}s") },
                )
            }
        }
        Text(
            "A longer delay gives you more time to cancel, but slows help in a real fall.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

/** Calls only after the dialog is confirmed. Leaves the screen, dialog included, when an alert countdown starts. */
@Composable
private fun CallForHelpButton(activeContact: String, onCallNow: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    val urgentColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
    )
    val largeButton = Modifier.fillMaxWidth().heightIn(min = 64.dp)
    Button(onClick = { confirming = true }, modifier = largeButton, colors = urgentColors) {
        Text("Call for help now", style = MaterialTheme.typography.titleLarge)
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Call for help?") },
            text = { Text("This will call $activeContact.", style = MaterialTheme.typography.titleLarge) },
            confirmButton = {
                Button(
                    onClick = { confirming = false; onCallNow() },
                    modifier = largeButton,
                    colors = urgentColors,
                ) { Text("Call", style = MaterialTheme.typography.titleLarge) }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirming = false }, modifier = largeButton) {
                    Text("Cancel", style = MaterialTheme.typography.titleLarge)
                }
            },
        )
    }
}
