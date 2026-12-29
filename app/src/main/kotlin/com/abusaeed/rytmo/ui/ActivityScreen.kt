package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.LoadTarget
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextAlign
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

    val grow = rememberEntrance(millis = 1600).value
    Rise(0) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val shown = steps?.let(::number) ?: "—"
            TickDial(
                236.dp, (steps ?: 0L) / goal.coerceAtLeast(1).toFloat() * grow, Palette.Move,
                tr("$shown steps of ${number(goal.toLong())}", "${number(goal.toLong())}-এর মধ্যে $shown পদক্ষেপ"),
            ) {
                Text(shown, fontFamily = NumberFont, fontSize = fixed(52.dp), lineHeight = fixed(58.dp), maxLines = 1)
                Text(
                    tr("steps of ${number(goal.toLong())}", "পদক্ষেপ, লক্ষ্য ${number(goal.toLong())}"),
                    color = Palette.Muted, fontSize = fixed(16.dp), lineHeight = fixed(21.dp), maxLines = 1,
                )
            }
            if (steps != null) {
                val left = goal - steps
                Text(
                    if (left <= 0) tr("Step goal reached", "পদক্ষেপের লক্ষ্য পূরণ হয়েছে")
                    else tr("${number(left.toLong())} steps to your goal", "লক্ষ্যে পৌঁছাতে আর ${number(left.toLong())} পদক্ষেপ"),
                    fontFamily = HeadingFont, fontSize = 21.sp, fontWeight = FontWeight.Medium,
                )
            }
        }
    }
    Rise(1) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(tr("Load", "লোড"), Modifier.weight(1f).alignByBaseline(), fontSize = 16.sp)
                Text(load?.let { decimal(it.load) } ?: "—", Modifier.alignByBaseline(), fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 26.sp)
            }
            val over = load != null && target != null && load.load > target.high
            val word = when {
                profile.age == 0 -> tr("Add your birth date to see it", "দেখতে জন্ম তারিখ দিন")
                target == null -> tr("Of ${Load.SCALE.toInt()}, an estimate", "${Load.SCALE.toInt()}-এর মধ্যে, আনুমানিক")
                load == null -> tr("Today’s goal ${decimal(target.low)}–${decimal(target.high)}", "আজকের লক্ষ্য ${decimal(target.low)}–${decimal(target.high)}")
                over -> tr("Above today’s goal, take it easy", "আজকের লক্ষ্য ছাড়িয়েছে, একটু হালকা থাকুন")
                load.load < target.low -> tr("Today’s goal ${decimal(target.low)}–${decimal(target.high)}", "আজকের লক্ষ্য ${decimal(target.low)}–${decimal(target.high)}")
                else -> tr("In today’s goal, ${decimal(target.low)}–${decimal(target.high)}", "আজকের লক্ষ্যের মধ্যে, ${decimal(target.low)}–${decimal(target.high)}")
            }
            TrackBar(
                load?.load, target?.low, target?.high, 0.0,
                target?.let { maxOf(it.high * 1.4, load?.load ?: 0.0) } ?: Load.SCALE, Palette.MoveDeep, word,
            )
            Text(word, color = if (over) Palette.Warn else Palette.Muted, fontSize = 14.sp)
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Tile(tr("Active calories", "অ্যাক্টিভ ক্যালরি"), if (kcal.isEmpty()) "—" else energyText(kcal.sumOf { it.value }, prefs.energyUnit), Modifier.weight(1f))
        Tile(tr("Distance", "দূরত্ব"), if (distance.isEmpty()) "—" else distanceText(distance.sumOf { it.value }, prefs.distanceUnit), Modifier.weight(1f))
    }

    if (steps == null || heart.isEmpty()) ReadNowCard(viewModel, state, openBand)

    Rise(2) { ZonesCard(load, max, rest, openProfile) }
    Rise(3) { TripsCard(viewModel, openTrips) }

    Sources.preferred(readings(DataType.EXERCISE)).sortedByDescending { it.time }.forEach { session ->
        Rise(3) { Exercise(session, heart) }
    }

    Rise(4) {
        FoldList {
            LoadWeekCard(state, profile)
            if (max != null && rest != null) RaisedFold(Load.activePeriods(heart, max, rest), rest)
            FoldCard("activity.hours", tr("Steps by hour", "ঘণ্টাভিত্তিক পদক্ষেপ")) {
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
            FitnessCard(state.days, profile, viewModel)
            BreathingCard(band)
        }
    }
}

@Composable
private fun Tile(name: String, value: String, modifier: Modifier) {
    Column(modifier.card().padding(horizontal = 14.dp, vertical = 11.dp)) {
        Muted(name)
        Text(value, fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 23.sp, maxLines = 1)
    }
}

/** Time spent in each heart rate zone. Zones above the highest one reached share a line. */
@Composable
private fun ZonesCard(load: Load.Result?, max: Double?, rest: Double?, openProfile: () -> Unit) {
    TintCard {
        val minutes = load?.zoneMinutes
        Row(Modifier.fillMaxWidth()) {
            Text(tr("Heart rate zones", "হার্ট রেট জোন"), Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (minutes != null) Text(hm(minutes.sum()), color = Palette.Brand, fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 17.sp)
        }
        if (max == null) {
            Muted(tr("Heart rate zones depend on your age.", "হার্ট রেট জোন বয়সের ওপর নির্ভর করে।"))
            Button(onClick = openProfile) { Text(tr("Add your date of birth", "জন্ম তারিখ দিন")) }
            return@TintCard
        }
        if (rest == null) {
            Muted(tr("Needs one night of sleep with the band first.", "আগে ব্যান্ড পরে এক রাত ঘুমাতে হবে।"))
            return@TintCard
        }
        if (minutes == null) {
            Muted(tr("No heart rate readings today.", "আজ হার্ট রেটের রিডিং নেই।"))
            return@TintCard
        }
        val longest = minutes.max().coerceAtLeast(1)
        val reached = (minutes.indexOfLast { it > 0 } + 1).coerceAtLeast(2)

        @Composable
        fun line(name: String, first: Int, time: Int) {
            Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.width(104.dp)) {
                    Text(name, fontSize = 15.sp, lineHeight = 19.sp, maxLines = 1)
                    val low = Load.lowerBound(first, max, rest).roundToInt()
                    Text(tr("from $low bpm", "$low bpm থেকে"), color = Palette.Muted, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1)
                }
                Box(Modifier.weight(1f)) { GrowBar(time / longest.toFloat(), Palette.zone(first), 8.dp) }
                Text(hm(time), Modifier.width(58.dp), fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 16.sp, textAlign = TextAlign.End, maxLines = 1)
            }
        }
        (1..reached).forEach { zone -> line(tr("Zone $zone", "জোন $zone"), zone, minutes[zone - 1]) }
        if (reached == 4) line(tr("Zone 5", "জোন ৫"), 5, 0)
        if (reached < 4) line(tr("Zone ${reached + 1} to 5", "জোন ${reached + 1} থেকে ৫"), reached + 1, 0)
    }
}

/** Stretches of the day with a clearly raised heart rate. */
@Composable
private fun RaisedFold(periods: List<Load.Active>, rest: Double) {
    val times = if (periods.isEmpty()) null else tr("${periods.size}×", "${periods.size} বার")
    FoldCard("activity.raised", tr("Raised heart rate", "হার্ট রেট বেশি ছিল"), times) {
        if (periods.isEmpty()) Muted(tr("No stretch of 10 minutes or more today.", "আজ ১০ মিনিট বা বেশি এমন সময় নেই।"))
        periods.forEach {
            Line("${clock(it.start)} – ${clock(it.end)}", "${it.averageHr} bpm", tr("highest ${it.maxHr}", "সর্বোচ্চ ${it.maxHr}"))
        }
        Muted(
            tr(
                "Probably exercise or heavy work. Zones start from your sleeping heart rate (${rest.roundToInt()} bpm), so sitting and light movement do not count.",
                "সম্ভবত ব্যায়াম বা ভারী কাজ। জোন আপনার ঘুমের হার্ট রেট (${rest.roundToInt()} bpm) থেকে ধরা হয়, তাই বসে থাকা বা হালকা নড়াচড়া গোনা হয় না।",
            ),
        )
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
