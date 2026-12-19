package com.kreativekoala.fallguard

import android.app.Application

class FallGuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // First, so a crash anywhere after this point is reported. Reports carry the flow name,
        // exception type/stack and device model only: never contact numbers, location or audio.
        FailureReporter.init(this, "fallguard", "afr_ddc666064ef9b96b0dba72e8e3fbf2b1", BuildConfig.VERSION_NAME)
        com.kreativekoala.whatsnew.WhatsNew.init(this)
    }
}
