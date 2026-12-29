package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.StageType
import com.abusaeed.rytmo.domain.Span
import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.abusaeed.rytmo.background.Background
import com.abusaeed.rytmo.background.Notices
import com.abusaeed.rytmo.data.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.Sample
import com.abusaeed.rytmo.domain.SleepAnalysis
import com.abusaeed.rytmo.domain.SleepPartKind
import com.abusaeed.rytmo.domain.Bedtime
import com.abusaeed.rytmo.domain.SleepPlan
import com.abusaeed.rytmo.domain.SleepScore
import com.abusaeed.rytmo.domain.Sources
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun SleepScreen(state: HomeState, profile: Profile, viewModel: HomeViewModel, openBand: () -> Unit, saveProfile: (Profile) -> Unit) {
    val date = LocalDay.current
    val zone = ZoneId.systemDefault()
    val day = state.days.on(date)
    val history = state.days.filter { it.date.isBefore(date) && !it.date.isBefore(date.minusDays(28)) }

    val asleep = day?.asleepMin
    if (day == null || asleep == null) {
        Rise(0) { ReadNowCard(viewModel, state, openBand) }
        Rise(1) { Tonight(profile, tonightPlan(state, profile), tonightBed(state, profile), saveProfile) }
    } else {
        val score = SleepAnalysis.score(day, profile.sleepNeedMin)!!
        val stages = Sources.preferredSleep(state.today?.sleep.orEmpty()).flatMap { it.stages }
        Rise(0) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(hm(asleep), fontFamily = NumberFont, fontWeight = FontWeight.Light, fontSize = fixed(64.dp), lineHeight = fixed(66.dp), maxLines = 1, softWrap = false)
                    val short = profile.sleepNeedMin - asleep
                    Text(
                        if (short >= 15) tr("${hm(short)} less than you need", "দরকারের চেয়ে ${hm(short)} কম")
                        else tr("About the sleep you need", "দরকার মতো ঘুম হয়েছে"),
                        fontSize = 16.sp,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val color = if (score.score >= 80) Palette.Good else if (score.score >= 60) Palette.Warn else Palette.Bad
                    Text("${score.score}", color = color, fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 34.sp)
                    Muted(tr("Sleep score", "ঘুমের স্কোর"))
                }
            }
        }
        Rise(1, Modifier.bleed()) {
            if (stages.isNotEmpty()) {
                Hypnogram(stages, tr("Sleep stages", "ঘুমের ধাপ"))
            } else {
                val bed = day.bedTime
                val wake = day.wakeTime
                if (bed != null && wake != null) Muted("${clock(bed)} – ${clock(wake)}", Modifier.padding(horizontal = 20.dp))
            }
        }
        LocalPrefs.current.fast?.let { fast ->
            val spans = stages.filter { it.type != StageType.AWAKE }.map { Span(it.start, it.end) }
            if (spans.isNotEmpty()) {
                val (before, after) = fast.split(spans, date, zone)
                Panel {
                    Line(tr("Asleep before sehri ended", "সেহরির শেষ সময়ের আগে ঘুম"), hm(before))
                    Line(tr("Asleep after it", "তার পরে ঘুম"), hm(after))
                }
            }
        }

        Rise(2) {
            // Being awake is a tile of its own only on a night that had some.
            val tiles = listOfNotNull(
                Triple(tr("Deep", "গভীর"), StageType.DEEP, day.deepMin to history.mapNotNull { it.deepMin }),
                Triple("REM", StageType.REM, day.remMin to history.mapNotNull { it.remMin }),
                Triple(tr("Light", "হালকা"), StageType.LIGHT, day.lightMin to history.mapNotNull { it.lightMin }),
                Triple(tr("Awake", "জেগে"), StageType.AWAKE, day.awakeMin to history.mapNotNull { it.awakeMin }).takeIf { (day.awakeMin ?: 0) > 0 },
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                tiles.chunked(if (tiles.size == 4) 2 else 3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        row.forEach { (name, type, numbers) -> Stage(name, stageColor(type), numbers.first, numbers.second, Modifier.weight(1f)) }
                    }
                }
            }
        }

        Rise(3) { Tonight(profile, tonightPlan(state, profile), tonightBed(state, profile), saveProfile) }

        Rise(4) {
            FoldList {
                ScoreFold(score, state, profile, date, zone)
                OwedFold(state, profile, date)
                NightFold(state, day)
            }
        }
    }
}

@Composable
private fun ScoreFold(score: SleepScore, state: HomeState, profile: Profile, date: LocalDate, zone: ZoneId) {
    FoldCard("sleep.score", tr("How the score is made", "স্কোর কীভাবে হয়"), first = true) {
        ScorePart(tr("Hours against need", "দরকারের তুলনায় সময়"), score.duration, Palette.Sleep)
        score.restorative?.let { ScorePart("Deep + REM", it, Palette.Rem) }
        ScorePart(tr("Unbroken sleep", "না ভাঙা ঘুম"), score.continuity, Palette.Oxygen)
        SleepAnalysis.biggestLoss(score)?.let { (part, points) ->
            val name = when (part) {
                SleepPartKind.DURATION -> tr("hours slept", "ঘুমের সময়")
                SleepPartKind.RESTORATIVE -> "deep + REM"
                SleepPartKind.CONTINUITY -> tr("broken sleep", "ভাঙা ঘুম")
            }
            Text(
                tr("Most points are lost on $name: $points.", "সবচেয়ে বেশি কাটা গেছে $name-এ: $points পয়েন্ট।"),
                Modifier.padding(top = 8.dp), fontSize = 15.sp,
            )
        }
        val regular = SleepAnalysis.consistency(date, state.days, zone)
        if (regular != null) {
            ScorePart(tr("Regular timing (last 7 days)", "নিয়মিততা (গত ৭ দিন)"), regular, Palette.Brand)
        } else {
            Muted(tr("Regularity appears after 4 nights in a week.", "সপ্তাহে ৪ রাত হলে নিয়মিততা দেখাবে।"))
        }
        Muted(tr("The score is an estimate.", "স্কোরটা আনুমানিক।"), Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun OwedFold(state: HomeState, profile: Profile, date: LocalDate) {
    val (minutes, nights) = SleepAnalysis.debt(date, state.days, profile.sleepNeedMin) ?: return
    FoldCard("sleep.owed", tr("Sleep owed this week", "এই সপ্তাহের ঘুমের ঘাটতি"), hm(minutes)) {
        Muted(
            tr(
                "How much less than you need, over $nights recorded nights this week.",
                "এই সপ্তাহের $nights রাতে দরকারের চেয়ে মোট যতটা কম ঘুম হয়েছে।",
            ),
        )
    }
}

@Composable
private fun NightFold(state: HomeState, day: DaySummary) {
    val from = day.bedTime ?: return
    val to = day.wakeTime ?: return
    FoldCard("sleep.night", tr("Heart rate and HRV asleep", "ঘুমের সময় হার্ট রেট ও HRV")) {
        fun during(samples: List<Sample>) = Sources.preferred(samples)
            .filter { !it.time.isBefore(from) && !it.time.isAfter(to) }
            .map { it.time to it.value }
        val heartName = tr("Heart rate", "হার্ট রেট")
        val heart = during(state.recent.heartRate)
        Muted("$heartName (bpm)")
        if (heart.isEmpty()) Muted(tr("No readings", "রিডিং নেই"))
        else TimeChart(heart, from, to, listOf(50, 70, 90), Palette.Heart, heartName, unit = "bpm")
        val hrv = during(state.recent.hrv)
        Muted("HRV (ms)")
        if (hrv.isEmpty()) Muted(tr("No readings", "রিডিং নেই"))
        else TimeChart(hrv, from, to, listOf(20, 60, 100), Palette.Hrv, "HRV", unit = "ms")
    }
}

/** One stage against the middle of your own last four weeks. */
@Composable
private fun Stage(name: String, color: Color, value: Int?, history: List<Int>, modifier: Modifier) {
    val usual = SleepAnalysis.typical(history)
    Column(modifier.card().padding(horizontal = 13.dp, vertical = 11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(color))
            Text(name, color = Palette.Muted, fontSize = 14.sp, maxLines = 1)
        }
        Text(value?.let { hm(it) } ?: "—", fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = fixed(22.dp), maxLines = 1, softWrap = false)
        val middle = usual?.let { hm(((it.low + it.high) / 2).roundToInt()) }
        Text(
            middle?.let { tr("usual $it", "সাধারণত $it") } ?: tr("needs 5 nights", "৫ রাত লাগবে"),
            color = Palette.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Switches the bed time reminder on. */
@Composable
private fun BedReminder() {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var on by remember { mutableStateOf(settings.bedNotice) }
    fun switchOn() {
        settings.bedNotice = true
        on = true
        Background.schedule(context)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) switchOn()
    }
    Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
        if (on) {
            Pill(tr("Reminder on ✓", "মনে করানো চালু ✓"), Palette.Brand)
        } else {
            PillButton(tr("Remind me", "মনে করিয়ে দিন"), {
                if (!Notices.allowed(context) && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                else switchOn()
            })
        }
    }
}

@Composable
private fun ScorePart(label: String, percent: Int, color: Color) {
    Column(Modifier.padding(top = 10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), fontSize = 14.sp)
            Text("$percent%", color = color, fontFamily = NumberFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        GrowBar(percent / 100f, color)
    }
}

/** Tonight's bedtime in one line; opened, how it was worked out and what can be changed. */
@Composable
private fun Tonight(profile: Profile, plan: SleepPlan, bedtime: Bedtime, saveProfile: (Profile) -> Unit) {
    val context = LocalContext.current
    val bed = bedtime.at
    var open by rememberSaveable { mutableStateOf(false) }
    TintCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Muted(tr("Tonight", "আজ রাতে"))
                Text(tr("In bed by ${clock(bed)}", "${clock(bed)}-এ বিছানায়"), fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 21.sp, lineHeight = 27.sp)
            }
            OutlinedButton(
                onClick = { open = !open },
                modifier = Modifier.heightIn(min = 46.dp),
                border = BorderStroke(1.5.dp, Palette.Brand),
            ) { Text(if (open) tr("Close", "বন্ধ") else tr("Change", "বদলান"), color = Palette.Brand, fontSize = 15.sp) }
        }
        if (!open) return@TintCard
        Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Step(Glyph.WINDDOWN, clock(bed - 45), tr("Wind down", "প্রস্তুতি"), Modifier.weight(1f))
            Step(Glyph.INBED, clock(bed), tr("In bed", "বিছানায়"), Modifier.weight(1f))
            Step(Glyph.WAKE, clock(profile.wakeAt), tr("Wake up ✎", "উঠবেন ✎"), Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable {
                TimePickerDialog(
                    context,
                    { _, hour, minute -> saveProfile(profile.copy(wakeAt = hour * 60 + minute)) },
                    profile.wakeAt / 60,
                    profile.wakeAt % 60,
                    false,
                ).show()
            })
        }
        Muted(tr("Tap the wake time to change it.", "ওঠার সময় বদলাতে তাতে চাপুন।"))
        SleepParts(plan)
        val usual = bedtime.usual
        if (bedtime.isStep && usual != null) {
            Muted(
                tr(
                    "You usually fall asleep about ${clock(usual)}. Half an hour earlier for now, then step by step toward ${clock(bedtime.goal)}.",
                    "আপনি সাধারণত ${clock(usual)}-এর দিকে ঘুমান। আপাতত আধা ঘণ্টা আগে, তারপর ধীরে ধীরে ${clock(bedtime.goal)}-এর দিকে।",
                ),
                Modifier.padding(top = 6.dp),
            )
        }
        BedReminder()
    }
}

@Composable
private fun Step(art: Art, time: String, label: String, modifier: Modifier) {
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ArtIcon(art, Palette.Brand, 28.dp)
        Text(time, Modifier.padding(top = 6.dp), fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 16.sp, maxLines = 1)
        Text(label, color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}
