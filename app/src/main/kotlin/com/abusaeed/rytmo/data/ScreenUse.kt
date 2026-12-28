package com.abusaeed.rytmo.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.abusaeed.rytmo.domain.ScreenChange
import com.abusaeed.rytmo.domain.ScreenDay
import com.abusaeed.rytmo.domain.ScreenTime
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * When the screen was on, from Android's usage record. Only the screen coming on and going off is
 * looked at, not which app was used, and nothing is stored or sent.
 */
object ScreenUse {
    fun allowed(context: Context): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Newest last. Android keeps this record for only about a week. Empty without access. */
    suspend fun days(context: Context): List<ScreenDay> = withContext(Dispatchers.IO) {
        if (!allowed(context)) return@withContext emptyList()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = Instant.now()
        val events = manager.queryEvents(now.minusSeconds(8 * 86_400L).toEpochMilli(), now.toEpochMilli())
            ?: return@withContext emptyList()
        val changes = mutableListOf<ScreenChange>()
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            val on = when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> true
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> false
                else -> continue
            }
            changes += ScreenChange(Instant.ofEpochMilli(event.timeStamp), on)
        }
        val found = ScreenTime.days(changes, ZoneId.systemDefault(), now)
        // The oldest day is usually only partly on record.
        if (found.size > 1) found.drop(1) else found
    }
}
