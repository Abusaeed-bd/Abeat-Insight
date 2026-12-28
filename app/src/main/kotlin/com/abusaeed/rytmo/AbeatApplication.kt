package com.abusaeed.rytmo

import android.app.Application
import com.abusaeed.rytmo.data.CrashLog
import com.abusaeed.rytmo.data.UpdateCopy

/** Runs before any screen, widget or background job, and so before the database is opened. */
class AbeatApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        // Failing to copy must not keep the app from opening.
        runCatching { UpdateCopy.atStart(this) }
    }
}
