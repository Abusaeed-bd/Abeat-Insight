package com.abusaeed.rytmo.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.abusaeed.rytmo.data.ScreenUse
import com.abusaeed.rytmo.domain.ScreenDay
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

/** Screen time of the last few days, once the person has allowed it in Android's settings. */
@Composable
fun ScreenTimeCard() {
    val context = LocalContext.current
    // Read again on return from Android's settings.
    var seen by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { seen++ }
    val allowed = remember(seen) { ScreenUse.allowed(context) }
    val days by produceState<List<ScreenDay>>(emptyList(), seen) { value = ScreenUse.days(context) }

    TintCard(Palette.Sleep) {
        CardHead(tr("Screen time", "স্ক্রিন টাইম"), Glyph.PHONE, Palette.Sleep)
        if (!allowed) {
            Text(
                tr(
                    "See how long the screen is on, and how much of that is late at night. The app looks only at when the screen is on, not at which apps you use. It stays on this phone.",
                    "স্ক্রিন কতক্ষণ চলে আর তার কতটা গভীর রাতে, দেখুন। অ্যাপ শুধু স্ক্রিন কখন চালু ছিল তা দেখে, কোন অ্যাপ চালান তা নয়। তথ্য ফোনেই থাকে।",
                ),
                Modifier.padding(top = 8.dp), fontSize = 14.sp, lineHeight = 21.sp,
            )
            Button(
                onClick = {
                    val own = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    // Not every phone can open this app's own line, so the whole list is the fallback.
                    runCatching { context.startActivity(own) }
                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } }
                },
                modifier = Modifier.padding(top = 10.dp),
            ) { Text(tr("Allow usage access", "Usage access চালু করুন")) }
            return@TintCard
        }
        if (days.isEmpty()) {
            Muted(tr("Android has no record to show yet.", "Android-এ এখনো দেখানোর মতো হিসাব নেই।"))
            return@TintCard
        }
        days.asReversed().forEach { day ->
            Line(
                DAY.format(day.date),
                hm(day.minutes),
                sub = if (day.lateMinutes >= 5) tr("${hm(day.lateMinutes)} after 11 at night", "রাত ১১টার পরে ${hm(day.lateMinutes)}") else null,
            )
        }
        Muted(tr("A day here runs from 4 in the morning. Today is not finished.", "এখানে দিন শুরু ভোর ৪টায়। আজকের দিন এখনো শেষ হয়নি।"))
    }
}
