package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.LoadTarget
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.DataType
import com.abusaeed.rytmo.domain.Load
import com.abusaeed.rytmo.domain.Sample
import com.abusaeed.rytmo.domain.Sources
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun ActivityScreen(
    state: HomeState,
    profile: Profile,
    viewModel: HomeViewModel,
    openProfile: () -> Unit,
    openTrips: (Long) -> Unit,
    openBand: () -> Unit,
) {
    val band = viewModel.band
    val zone = ZoneId.systemDefault()
    fun readings(type: DataType) = state.today?.readings?.get(type).orEmpty()
    val heart = Sources.preferred(readings(DataType.HEART_RATE))
    val max = Load.maxHeartRate(profile.age)
    val rest = Load.restingHeartRate(state.days, LocalDay.current)
    val load = if (max != null && rest != null) Load.compute(heart, max, rest) else null
    val prefs = LocalPrefs.current

    // Each app counts steps on its own; one is shown at a time and they are never added up.
    val stepSamples = readings(DataType.STEPS)
    val bySource = stepSamples.groupBy { it.source }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val source = chosen?.takeIf { it in bySource } ?: Sources.preferredTotal(stepSamples).firstOrNull()?.source
    val list = source?.let { bySource.getValue(it) }.orEmpty()
    val steps = if (source == null) null else list.sumOf { it.value }.toLong()
    val goal = profile.stepGoal
    val target = LoadTarget.daily(LocalDay.current, state.days, profile.sleepNeedMin)
    val kcal = Sources.preferredTotal(readings(DataType.ACTIVE_KCAL))
    val distance = Sources.preferredTotal(readings(DataType.DISTANCE))

    Rise(0) {
        TintCard(Palette.Move) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Rings(
                    listOf(
                        (steps?.let { it / goal.toFloat() } ?: 0f) to Palette.Move,
                        (load?.let { (it.load / Load.SCALE).toFloat() } ?: 0f) to Palette.MoveDeep,
                    ),
                    130.dp,
                    tr("Steps and load today", "আজকের পদক্ষেপ ও লোড"),
                ) { IconChip(Glyph.STEPS, Palette.Move) }
                Column(Modifier.weight(1f)) {
                    Text(steps?.let(::number) ?: "—", color = Palette.Move, fontFamily = NumberFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, maxLines = 1)
                    Muted(tr("steps · goal ${number(goal.toLong())}", "পদক্ষেপ · লক্ষ্য ${number(goal.toLong())}"))
                    Text(
                        load?.let { decimal(it.load) } ?: "—",
                        Modifier.padding(top = 6.dp),
                        color = Palette.MoveDeep, fontFamily = NumberFont, fontWeight = FontWeight.Bold, fontSize = 32.sp,
                    )
                    Muted(
                        when {
                            profile.age == 0 -> tr("load · add your birth date", "লোড · জন্ম তারিখ দিন")
                            target == null -> tr("load, of 21 (estimate)", "লোড, ২১-এর মধ্যে (আনুমানিক)")
                            else -> tr("load · goal ${decimal(target.low)}–${decimal(target.high)}", "লোড · লক্ষ্য ${decimal(target.low)}–${decimal(target.high)}")
                        },
                    )
                }
            }
            if (steps != null) {
                val left = goal - steps
                Text(
                    if (left <= 0) tr("Step goal reached.", "পদক্ষেপের লক্ষ্য পূরণ হয়েছে।")
                    else tr("${number(left.toLong())} steps to your goal.", "লক্ষ্যে পৌঁছাতে আর ${number(left.toLong())} পদক্ষেপ।"),
                    Modifier.padding(top = 10.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            if (load != null && target != null && load.load > target.high) {
                Text(
                    tr("Load is above today’s goal, take it easy.", "লোড আজকের লক্ষ্য ছাড়িয়েছে, এবার একটু হালকা থাকুন।"),
                    Modifier.padding(top = 4.dp), color = Palette.Warn, fontSize = 14.sp,
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Palette.Line)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Muted(tr("Active calories", "অ্যাক্টিভ ক্যালরি"))
                    BigValue(if (kcal.isEmpty()) "—" else energyText(kcal.sumOf { it.value }, prefs.energyUnit), size = 18)
                }
                Column(Modifier.weight(1f)) {
                    Muted(tr("Distance", "দূরত্ব"))
                    BigValue(if (distance.isEmpty()) "—" else distanceText(distance.sumOf { it.value }, prefs.distanceUnit), size = 18)
                }
            }
        }
    }

    if (steps == null || heart.isEmpty()) ReadNowCard(viewModel, state, openBand)

    Rise(2) { TripsCard(viewModel, openTrips) }

    Sources.preferred(readings(DataType.EXERCISE)).sortedByDescending { it.time }.forEach { session ->
        Rise(2) { Exercise(session, heart) }
    }

    FoldGroup(
        "activity.more", tr("More", "আরও"),
        tr("Weekly load, zones, steps by hour, fitness, breathing", "সপ্তাহের লোড, জোন, ঘণ্টার পদক্ষেপ, ফিটনেস, শ্বাস"), Glyph.INSIGHTS,
    ) {
        Rise(3) { LoadWeekCard(state, profile) }
        Rise(3) {
            val inZones = load?.zoneMinutes?.sum()?.let { hm(it) }
            FoldCard("activity.zones", tr("Heart rate zones", "হার্ট রেট জোন"), Glyph.ZONES, Palette.Move, inZones, tint = null) {
                if (max == null) {
                    Muted(tr("Heart rate zones depend on your age.", "হার্ট রেট জোন বয়সের ওপর নির্ভর করে।"))
                    Button(onClick = openProfile) { Text(tr("Add your date of birth", "জন্ম তারিখ দিন")) }
                } else if (rest == null) {
                    Muted(tr("Needs one night of sleep with the band first.", "আগে ব্যান্ড পরে এক রাত ঘুমাতে হবে।"))
                } else if (load == null) {
                    Muted(tr("No heart rate readings today.", "আজ হার্ট রেটের রিডিং নেই।"))
                } else {
                    val longest = load.zoneMinutes.max().coerceAtLeast(1)
                    (5 downTo 1).forEach { zoneNumber ->
                        val low = Load.lowerBound(zoneNumber, max, rest).roundToInt()
                        val minutes = load.zoneMinutes[zoneNumber - 1]
                        Column(Modifier.padding(top = 10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                Text(tr("Zone $zoneNumber", "জোন $zoneNumber"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(tr("  from $low bpm", "  $low bpm থেকে"), Modifier.weight(1f), color = Palette.Muted, fontSize = 13.sp)
                                Text(hm(minutes), fontFamily = NumberFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            GrowBar(minutes / longest.toFloat(), Palette.zone(zoneNumber), 8.dp)
                        }
                    }
                    Muted(
                        tr(
                            "Zones start from your sleeping heart rate (${rest.roundToInt()} bpm), so sitting and light movement do not count.",
                            "জোন আপনার ঘুমের হার্ট রেট (${rest.roundToInt()} bpm) থেকে ধরা হয়, তাই বসে থাকা বা হালকা নড়াচড়া গোনা হয় না।",
                        ),
                    )
                }
            }
        }

        if (max != null && rest != null) {
            val periods = Load.activePeriods(heart, max, rest)
            Rise(4) {
                val times = if (periods.isEmpty()) null else tr("${periods.size}×", "${periods.size} বার")
                FoldCard("activity.raised", tr("Raised heart rate", "হার্ট রেট বেশি ছিল"), Glyph.HEART, Palette.Heart, times, tint = null) {
                    if (periods.isEmpty()) Muted(tr("No stretch of 10 minutes or more today.", "আজ ১০ মিনিট বা বেশি এমন সময় নেই।"))
                    periods.forEach {
                        Line(
                            "${clock(it.start)} – ${clock(it.end)}",
                            "${it.averageHr} bpm",
                            tr("highest ${it.maxHr}", "সর্বোচ্চ ${it.maxHr}"),
                        )
                    }
                    Muted(tr("Probably exercise or heavy work. Walks and rides are listed above.", "সম্ভবত ব্যায়াম বা ভারী কাজ। হাঁটা ও যাতায়াত উপরের তালিকায় আছে।"))
                }
            }
        }

        Rise(5) {
            FoldCard("activity.hours", tr("Steps by hour", "ঘণ্টাভিত্তিক পদক্ষেপ"), Glyph.STEPS, Palette.Move, tint = null) {
                if (source == null) {
                    Muted(tr("No data", "ডেটা নেই"))
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        bySource.forEach { (name, records) ->
                            FilterChip(
                                selected = name == source,
                                onClick = { chosen = name },
                                label = { Text("${appName(name)} ${number(records.sumOf { it.value }.toLong())}") },
                            )
                        }
                    }
                    val byHour = list.groupBy { it.time.atZone(zone).hour }
                    BarChart(
                        (0..23).map { hour -> byHour[hour]?.sumOf { it.value } },
                        (0..23).map { if (it % 3 == 0) shortTime(it * 60) else "" },
                        Palette.Move,
                        tr("Steps by hour", "ঘণ্টাভিত্তিক পদক্ষেপ"),
                        detail = { hour ->
                            val count = byHour[hour]?.sumOf { it.value }?.toLong()
                            "${hourSpan(hour)} · " + if (count == null) tr("no data", "ডেটা নেই")
                            else tr("${number(count)} steps", "${number(count)} পদক্ষেপ")
                        },
                    )
                    Muted(tr("Each app counts separately. They are never added together.", "প্রতিটা অ্যাপ আলাদা গোনে। কখনো যোগ করা হয় না।"))
                }
            }
        }

        Rise(6) { FitnessCard(state.days, profile, viewModel) }
        Rise(7) { BreathingCard(band) }
    }
}

/** One recorded session, with the heart rate measured while it lasted. */
@Composable
private fun Exercise(session: Sample, heart: List<Sample>) {
    val end = session.time.plusSeconds((session.value * 60).toLong())
    val during = heart.filter { !it.time.isBefore(session.time) && !it.time.isAfter(end) }.sortedBy { it.time }
    TintCard(Palette.Move) {
        CardHead(tr("Exercise", "ব্যায়াম"), Glyph.ACTIVITY, Palette.Move) {
            BigValue("${session.value.roundToInt()}", tr("min", "মিনিট"), Palette.Move, 26)
        }
        Muted("${clock(session.time)} · ${appName(session.source)}")
        if (during.size >= 2) {
            Row(Modifier.padding(vertical = 4.dp)) {
                Pill(tr("Average ${during.map { it.value }.average().roundToInt()} bpm", "গড় ${during.map { it.value }.average().roundToInt()} bpm"), Palette.Heart)
            }
            TimeChart(during.map { it.time to it.value }, session.time, end, listOf(80, 120), Palette.Heart, tr("Heart rate", "হার্ট রেট"), peaks = 0, unit = "bpm")
        }
    }
}
