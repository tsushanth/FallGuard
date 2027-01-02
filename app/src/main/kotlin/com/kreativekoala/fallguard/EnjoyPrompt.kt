package com.kreativekoala.fallguard

import android.content.Context
import com.kreativekoala.enjoy.Enjoy

/**
 * App glue for "Enjoying FallGuard?" (RatingKit-Android `:enjoy`). A success is opening FallGuard with monitoring on and no
 * alert (recorded at most once per process), so the module's rule (3 such opens on 3 different days, or 5 in total, once per
 * install) means "has been watching for a few days". The question is offered only on the main screen while the state is
 * MONITORING, and is removed the moment an alert countdown or call starts (MainActivity).
 *
 * Sink: EmailSink. Nothing is sent to a server: Yes and Skip go nowhere, and a typed "What could be better?" note opens the
 * mail app addressed to support, which the person sends themselves. HttpSink (kreativekoala.llc/api/feedback) needs Play
 * Data safety to declare App activity for this app first, which was not confirmed on 2026-12-19.
 */
object EnjoyPrompt {
    const val SUPPORT_EMAIL = "support@kreativekoala.llc"

    const val PLACEMENT_HOME = "home"

    /** After the WhatsNew moment (1.5 s), so a due WhatsNew card always goes first and the question then stays away. */
    const val SHOW_DELAY_MS = 2000L

    @Volatile private var recordedThisProcess = false

    fun recordMonitoringDay(context: Context) {
        if (recordedThisProcess) return
        recordedThisProcess = true
        Enjoy.recordSuccess(context)
    }
}
