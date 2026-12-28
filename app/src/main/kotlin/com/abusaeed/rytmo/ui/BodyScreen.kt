package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.Vital
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

private class Row3(val name: String, val glyph: Art, val color: Color, val unit: String, val minSpread: Double, val pick: (DaySummary) -> Double?)

@Composable
fun BodyScreen(state: HomeState, profile: Profile, notes: Notes, viewModel: HomeViewModel, openBand: () -> Unit) {
    val date = LocalDay.current
    val zone = ZoneId.systemDefault()
    val start = date.atStartOfDay(zone).toInstant()
    val end = date.plusDays(1).atStartOfDay(zone).toInstant()
    fun readings(type: DataType) = Sources.preferred(state.today?.readings?.get(type).orEmpty()).sortedBy { it.time }

    val vitals = listOf(
        Row3("HRV", Glyph.HRV, Palette.Hrv, "ms", 3.0) { it.hrvMs },
        Row3(tr("Sleeping heart rate", "ঘুমের হার্ট রেট"), Glyph.HEART, Palette.Heart, "bpm", 2.0) { it.sleepHr },
        Row3("SpO₂", Glyph.SPO2, Palette.Oxygen, "%", 0.7) { it.spo2 },
    ).map { it to HealthMonitor.check(date, state.days, it.minSpread, it.pick) }
    val judged = vitals.filter { it.second.value != null && it.second.range != null }
    val inRange = judged.count { it.second.status == VitalStatus.IN_RANGE }

    if (readings(DataType.HEART_RATE).isEmpty() && readings(DataType.HRV).isEmpty()) ReadNowCard(viewModel, state, openBand)

    Rise(0) {
        TintCard(Palette.Heart) {
            CardHead(tr("Last night", "গত রাত"), Glyph.HEART, Palette.Heart) {
                if (judged.isNotEmpty()) {
                    Pill(
                        tr("$inRange of ${judged.size} in range", "${judged.size}টার মধ্যে $inRange টা ঠিক"),
                        if (inRange == judged.size) Palette.Good else Palette.Warn,
                    )
                }
            }
            if (judged.isNotEmpty()) {
                val off = judged.filter { it.second.status != VitalStatus.IN_RANGE }.joinToString { it.first.name }
                Text(
                    if (off.isEmpty()) tr("Last night was within your usual.", "গত রাত আপনার স্বাভাবিকের মধ্যে ছিল।")
                    else tr("Outside your usual: $off.", "স্বাভাবিকের বাইরে: $off।"),
                    Modifier.padding(top = 8.dp), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            // What is outside the usual, or still unknown, first and in full; the rest is one line each.
            val (fine, look) = vitals.partition { it.second.status == VitalStatus.IN_RANGE }
            look.forEach { (row, vital) ->
                val (status, statusColor) = vitalWord(vital)
                Column(Modifier.padding(top = 8.dp)) {
                    VitalRow(row, vital, statusColor)
                    val value = vital.value
                    val range = vital.range
                    if (value != null && range != null) {
                        RangeBar(value, range.low, range.high, statusColor, status)
                        Muted(tr("usual ${range.low.roundToInt()} – ${range.high.roundToInt()} ${row.unit}", "সাধারণত ${range.low.roundToInt()} – ${range.high.roundToInt()} ${row.unit}"))
                    } else {
                        Text(status, color = statusColor, fontSize = 13.sp)
                    }
                }
            }
            fine.forEach { (row, vital) -> VitalRow(row, vital, Palette.Ink) }
            Muted(
                tr(
                    "Compares last night with your own last 28 days. It does not detect illness.",
                    "গত রাতকে আপনার নিজের গত ২৮ দিনের সাথে মেলায়। এটা রোগ ধরতে পারে না।",
                ),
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
            Text(tr("Today’s readings", "আজকের রিডিং"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
            BigValue("${last.value.roundToInt()}", listOf(unit, clock(last.time)).filter { it.isNotEmpty() }.joinToString(" · "), size = 36)
            when (picked) {
                BodyReading.HEART -> HourlyRange(DayDetail.hourly(heart, zone), tr("Heart rate by hour", "ঘণ্টাভিত্তিক হার্ট রেট"))
                BodyReading.HRV -> {
                    TimeChart(hrv.map { it.time to it.value }, start, end, listOf(20, 60, 100), color, "HRV", usualHrv, unit = "ms")
                    if (usualHrv != null) Muted(tr("Dashed line: your usual night, ${usualHrv.roundToInt()} ms", "কাটা দাগ: আপনার রাতের স্বাভাবিক, ${usualHrv.roundToInt()} ms"))
                }
                BodyReading.OXYGEN -> TimeChart(spo2.map { it.time to it.value }, start, end, listOf(94, 97, 100), color, "SpO2", peaks = 0, unit = "%")
                BodyReading.STRESS -> if (stress.size > 1) TimeChart(stress.map { it.time to it.value }, start, end, listOf(30, 60, 80), color, "Stress", unit = "stress")
            }
            val low = list.minOf { it.value }.roundToInt()
            val high = list.maxOf { it.value }.roundToInt()
            Muted(tr("Lowest $low · Highest $high", "সর্বনিম্ন $low · সর্বোচ্চ $high"))
            if (picked == BodyReading.STRESS) {
                val average = stress.map { it.value }.average().roundToInt()
                Muted(tr("Average $average. The band's own number, not a medical measure.", "গড় $average। ব্যান্ডের নিজস্ব সংখ্যা, চিকিৎসার মাপ নয়।"))
            }
        }
    }

    Rise(2) { MeasuresCard(profile, notes, viewModel) }
    Rise(3) { ResilienceCard(state, profile) }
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
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Line)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        BodyReading.entries.forEach { reading ->
            val on = reading == BodyReading.picked
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Palette.Brand else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { BodyReading.picked = reading },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when (reading) {
                        BodyReading.HEART -> tr("Heart", "হার্ট")
                        BodyReading.HRV -> "HRV"
                        BodyReading.OXYGEN -> tr("Oxygen", "অক্সিজেন")
                        BodyReading.STRESS -> tr("Stress", "চাপ")
                    },
                    color = if (on) Palette.OnBrand else Palette.Muted,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun VitalRow(row: Row3, vital: Vital, color: Color) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(row.name, Modifier.weight(1f), fontSize = 14.sp)
        BigValue(vital.value?.let { "${it.roundToInt()}" } ?: "—", if (vital.value == null) "" else row.unit, color, 20)
    }
}
