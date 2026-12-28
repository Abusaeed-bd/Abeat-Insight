package com.abusaeed.rytmo.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.Compare
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.Measure
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * A short text about the last week that the person sends to someone of their choosing, through
 * whichever app they pick. Nothing is sent by itself, and the whole text is shown first.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyShareCard(days: List<DaySummary>, profile: Profile) {
    val context = LocalContext.current
    val week = remember(days, profile.sleepNeedMin) {
        Compare.windows(LocalDate.now(), days, 7, profile.sleepNeedMin).associate { it.measure to it.now }
    }
    var sleep by rememberSaveable { mutableStateOf(true) }
    var steps by rememberSaveable { mutableStateOf(true) }
    var heart by rememberSaveable { mutableStateOf(false) }
    var recovery by rememberSaveable { mutableStateOf(false) }

    val lines = mutableListOf<String>()
    val slept = week[Measure.ASLEEP]
    if (sleep && slept != null) lines += tr("Sleep a night: ${hm(slept.roundToInt())}", "রাতে ঘুম: ${hm(slept.roundToInt())}")
    val walked = week[Measure.STEPS]
    if (steps && walked != null) lines += tr("Steps a day: ${number(walked.toLong())}", "দিনে পদক্ষেপ: ${number(walked.toLong())}")
    val beat = week[Measure.SLEEP_HR]
    if (heart && beat != null) lines += tr("Sleeping heart rate: ${beat.roundToInt()}", "ঘুমের হার্ট রেট: ${beat.roundToInt()}")
    val recovered = week[Measure.RECOVERY]
    if (recovery && recovered != null) lines += tr("Recovery: ${recovered.roundToInt()}%", "রিকভারি: ${recovered.roundToInt()}%")
    val heading = tr("My last 7 days (Abeat Insight)", "আমার শেষ ৭ দিন (Abeat Insight)")
    val text = (listOf(heading) + lines).joinToString("\n")

    TintCard(Palette.Brand) {
        CardHead(tr("Send to family", "পরিবারকে পাঠান"), Glyph.LINK, Palette.Brand)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = sleep, onClick = { sleep = !sleep }, label = { Text(tr("Sleep", "ঘুম")) })
            FilterChip(selected = steps, onClick = { steps = !steps }, label = { Text(tr("Steps", "পদক্ষেপ")) })
            FilterChip(selected = heart, onClick = { heart = !heart }, label = { Text(tr("Heart rate", "হার্ট রেট")) })
            FilterChip(selected = recovery, onClick = { recovery = !recovery }, label = { Text("Recovery") })
        }
        if (lines.isEmpty()) {
            Muted(tr("Choose something above. An average needs 4 days of the week.", "উপরে কিছু বেছে নিন। গড়ের জন্য সপ্তাহের ৪ দিনের ডেটা লাগে।"))
        } else {
            Text(text, Modifier.padding(vertical = 8.dp), fontSize = 14.sp, lineHeight = 21.sp)
        }
        Button(
            enabled = lines.isNotEmpty(),
            onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                runCatching { context.startActivity(Intent.createChooser(send, null)) }
            },
        ) { Text(tr("Send", "পাঠান")) }
        Muted(tr("Nothing is sent by itself. Each time you choose who gets it.", "নিজে থেকে কিছু যায় না। প্রতিবার আপনি ঠিক করেন কে পাবে।"))
    }
}
