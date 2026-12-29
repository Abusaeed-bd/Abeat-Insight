package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.Vital
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.DataType
import com.abusaeed.rytmo.domain.DayDetail
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.HealthMonitor
import com.abusaeed.rytmo.domain.Sources
import com.abusaeed.rytmo.domain.VitalStatus
import java.time.ZoneId
import kotlin.math.roundToInt

private class Row3(val name: String, val color: Color, val unit: String, val minSpread: Double, val pick: (DaySummary) -> Double?)

@Composable
fun BodyScreen(state: HomeState, profile: Profile, notes: Notes, viewModel: HomeViewModel, openBand: () -> Unit) {
    val date = LocalDay.current
    val zone = ZoneId.systemDefault()
    val start = date.atStartOfDay(zone).toInstant()
    val end = date.plusDays(1).atStartOfDay(zone).toInstant()
    fun readings(type: DataType) = Sources.preferred(state.today?.readings?.get(type).orEmpty()).sortedBy { it.time }

    val vitals = listOf(
        Row3(tr("Sleeping heart rate", "ঘুমের হার্ট রেট"), Palette.Heart, "bpm", 2.0) { it.sleepHr },
        Row3("HRV", Palette.Hrv, "ms", 3.0) { it.hrvMs },
        Row3(tr("Oxygen", "অক্সিজেন"), Palette.Oxygen, "%", 0.7) { it.spo2 },
    ).map { it to HealthMonitor.check(date, state.days, it.minSpread, it.pick) }

    if (readings(DataType.HEART_RATE).isEmpty() && readings(DataType.HRV).isEmpty()) ReadNowCard(viewModel, state, openBand)

    Rise(0) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
            NightLine(vitals)
            vitals.forEachIndexed { i, (row, vital) ->
                if (i > 0) HorizontalDivider(color = Palette.Line)
                VitalTrack(row, vital)
            }
            Muted(
                tr(
                    "Against your own last 28 days. It does not detect illness.",
                    "আপনার নিজের গত ২৮ দিনের সাথে মেলানো। এটা রোগ ধরতে পারে না।",
                ),
                Modifier.padding(top = 4.dp),
            )
        }
    }

    val heart = readings(DataType.HEART_RATE)
    val hrv = readings(DataType.HRV)
    val usualHrv = state.days.filter { it.date.isBefore(date) && !it.date.isBefore(date.minusDays(28)) }
        .mapNotNull { it.hrvMs }.takeIf { it.size >= HealthMonitor.MIN_NIGHTS }?.average()
    val spo2 = readings(DataType.SPO2)
    val stress = state.today?.stress.orEmpty().sortedBy { it.time }
    Rise(1) {
        TintCard {
            ReadingPicker()
            val picked = BodyReading.picked
            val (list, color, unit) = when (picked) {
                BodyReading.HEART -> Triple(heart, Palette.Heart, "bpm")
                BodyReading.HRV -> Triple(hrv, Palette.Hrv, "ms")
                BodyReading.OXYGEN -> Triple(spo2, Palette.Oxygen, "%")
                BodyReading.STRESS -> Triple(stress, Palette.Energy, "")
            }
            val last = list.lastOrNull()
            if (last == null) {
                Muted(
                    if (picked == BodyReading.STRESS) {
                        tr(
                            "No readings. Read the band in Settings, under BioKoop band.",
                            "রিডিং নেই। Settings-এর BioKoop ব্যান্ড থেকে পড়ুন।",
                        )
                    } else {
                        tr("No readings today.", "আজ রিডিং নেই।")
                    },
                )
                return@TintCard
            }
            val low = list.minOf { it.value }.roundToInt()
            val high = list.maxOf { it.value }.roundToInt()
            Row(Modifier.fillMaxWidth()) {
                Text("${last.value.roundToInt()}", Modifier.alignByBaseline(), fontFamily = NumberFont, fontSize = 36.sp, maxLines = 1)
                Muted("  " + listOf(unit, clock(last.time)).filter { it.isNotEmpty() }.joinToString(" · "), Modifier.weight(1f).alignByBaseline())
                Muted(tr("$low to $high today", "আজ $low থেকে $high"), Modifier.alignByBaseline())
            }
            when (picked) {
                BodyReading.HEART -> HourlyRange(DayDetail.hourly(heart, zone), tr("Heart rate by hour", "ঘণ্টাভিত্তিক হার্ট রেট"))
                BodyReading.HRV -> {
                    TimeChart(hrv.map { it.time to it.value }, start, end, listOf(20, 60, 100), color, "HRV", usualHrv, unit = "ms")
                    if (usualHrv != null) Muted(tr("Dashed line: your usual night, ${usualHrv.roundToInt()} ms", "কাটা দাগ: আপনার রাতের স্বাভাবিক, ${usualHrv.roundToInt()} ms"))
                }
                BodyReading.OXYGEN -> TimeChart(spo2.map { it.time to it.value }, start, end, listOf(94, 97, 100), color, "SpO2", peaks = 0, unit = "%")
                BodyReading.STRESS -> if (stress.size > 1) TimeChart(stress.map { it.time to it.value }, start, end, listOf(30, 60, 80), color, "Stress", unit = "stress")
            }
            if (picked == BodyReading.STRESS) {
                val average = stress.map { it.value }.average().roundToInt()
                Muted(tr("Average $average. The band's own number, not a medical measure.", "গড় $average। ব্যান্ডের নিজস্ব সংখ্যা, চিকিৎসার মাপ নয়।"))
            }
        }
    }

    Rise(2) {
        FoldList {
            MeasuresCard(profile, notes, viewModel)
            ResilienceCard(state, profile)
        }
    }
}

/** What the readings card on Body shows; the cards on Today pick it before they open Body. */
enum class BodyReading {
    HEART, HRV, OXYGEN, STRESS;

    companion object {
        var picked by mutableStateOf(HEART)
    }
}

@Composable
private fun ReadingPicker() {
    PillSwitch(
        BodyReading.entries.map {
            it to when (it) {
                BodyReading.HEART -> tr("Heart", "হার্ট")
                BodyReading.HRV -> "HRV"
                BodyReading.OXYGEN -> tr("Oxygen", "অক্সিজেন")
                BodyReading.STRESS -> tr("Stress", "চাপ")
            }
        },
        BodyReading.picked,
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
    ) { BodyReading.picked = it }
}

/** Last night in a sentence: as usual, or what was not. */
@Composable
private fun NightLine(vitals: List<Pair<Row3, Vital>>) {
    val judged = vitals.filter { it.second.value != null && it.second.range != null }
    val off = judged.filter { it.second.status != VitalStatus.IN_RANGE }.joinToString { it.first.name }
    val start = tr("Last night ", "গত রাত ")
    val (rest, color) = when {
        judged.isEmpty() && vitals.all { it.second.value == null } -> tr("has no readings", "এর রিডিং নেই") to Palette.Muted
        judged.isEmpty() -> tr("is noted, still learning your usual", "জমা হলো, আপনার স্বাভাবিকটা শিখছি") to Palette.Muted
        off.isEmpty() -> tr("was as usual", "ছিল স্বাভাবিক") to Palette.Good
        else -> tr("was not as usual: $off", "স্বাভাবিকের বাইরে: $off") to Palette.Warn
    }
    Text(
        buildAnnotatedString {
            append(start)
            withStyle(SpanStyle(color = color)) { append(rest) }
        },
        fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 32.sp,
    )
}

@Composable
private fun VitalTrack(row: Row3, vital: Vital) {
    val (word, wordColor) = vitalWord(vital)
    val value = vital.value
    val range = vital.range
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(row.name, Modifier.weight(1f).alignByBaseline(), fontSize = 16.sp)
            Text(value?.let { "${it.roundToInt()}" } ?: "—", Modifier.alignByBaseline(), fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 26.sp, maxLines = 1)
            if (value != null) Muted(" ${row.unit}", Modifier.alignByBaseline())
        }
        if (range != null) {
            // The usual stretch takes the middle half of the line, and a value far outside still fits.
            val half = (range.high - range.low) / 2
            TrackBar(
                value, range.low, range.high,
                minOf(range.low - half, value ?: range.low), maxOf(range.high + half, value ?: range.high), row.color, word,
            )
        }
        Row(Modifier.fillMaxWidth()) {
            if (range != null) Muted(tr("usual ${range.low.roundToInt()}–${range.high.roundToInt()}", "সাধারণত ${range.low.roundToInt()}–${range.high.roundToInt()}"), Modifier.weight(1f))
            if (vital.status != VitalStatus.IN_RANGE) Text(word, color = wordColor, fontSize = 14.sp)
        }
    }
}
