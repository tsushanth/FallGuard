package com.kreativekoala.fallguard

import android.app.Application

class FallGuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // First, so a crash anywhere after this point is reported. Reports carry the flow name,
        // exception type/stack and device model only: never contact numbers, location or audio.
        FailureReporter.init(this, "fallguard", "afr_ddc666064ef9b96b0dba72e8e3fbf2b1", BuildConfig.VERSION_NAME)
        com.kreativekoala.whatsnew.WhatsNew.init(this)
        // "Enjoying FallGuard?" (RatingKit-Android :enjoy): EmailSink, nothing is sent unless the person emails it. See EnjoyPrompt.
        com.kreativekoala.enjoy.Enjoy.init(this, com.kreativekoala.enjoy.Enjoy.Config(appName = "FallGuard", sink = com.kreativekoala.enjoy.EmailSink(EnjoyPrompt.SUPPORT_EMAIL), replyEmail = EnjoyPrompt.SUPPORT_EMAIL))
    }
}
