package com.abusaeed.rytmo.ui

import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.Drift
import com.abusaeed.rytmo.domain.DriftMeasure
import com.abusaeed.rytmo.domain.Drifts
import com.abusaeed.rytmo.domain.Measure
import com.abusaeed.rytmo.domain.MonthStats
import com.abusaeed.rytmo.domain.Months
import com.abusaeed.rytmo.domain.WalkTrend
import com.abusaeed.rytmo.domain.WalkTrendResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Slow changes over the last week; nothing is shown when nothing has moved. One change is a single
 * line that opens. When several move together the advice to rest or see a doctor always shows.
 */
@Composable
fun DriftCard(days: List<DaySummary>) {
    val today = LocalDay.current
    val found = remember(days, today) { Drifts.of(today, days) }
    if (found.isEmpty()) return
    val several = found.size > 1
    var open by rememberSaveable { mutableStateOf(false) }
    val state = if (open) tr("open", "খোলা") else tr("closed", "বন্ধ")
    TintCard(
        Palette.Warn,
        Modifier.clip(CardShape).clickable(role = Role.Button) { open = !open }.semantics { stateDescription = state },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconChip(Glyph.INSIGHTS, Palette.Warn)
            Column(Modifier.weight(1f)) { found.forEach { DriftLine(it) } }
            Text(if (open) "▲" else "▼", color = Palette.Muted, fontSize = 11.sp)
        }
        if (several) {
            Text(
                tr("Several things moved together. Give rest and sleep some room, and see a doctor if you feel unwell.", "কয়েকটা জিনিস একসাথে বদলেছে। বিশ্রাম ও ঘুমে নজর দিন, অসুস্থ লাগলে ডাক্তার দেখান।"),
                Modifier.padding(top = 8.dp), fontSize = 14.sp, lineHeight = 21.sp,
            )
        }
        if (open) {
            Muted(tr("The average of the last 7 days against the 4 weeks before. One night can still be normal.", "শেষ ৭ দিনের গড়, আগের ৪ সপ্তাহের তুলনায়। কোনো এক রাত স্বাভাবিকও হতে পারে।"), Modifier.padding(top = 8.dp))
            if (!several) {
                Muted(tr("This is only a change in your numbers, not a sign of any illness by itself.", "এটা শুধু আপনার সংখ্যার পরিবর্তন, নিজে থেকে কোনো রোগের লক্ষণ নয়।"))
            }
        }
    }
}

@Composable
private fun DriftLine(drift: Drift) {
    val (name, values) = when (drift.measure) {
        DriftMeasure.SLEEP_HR -> tr("Sleeping HR up this week", "সপ্তাহে ঘুমের হার্ট রেট বেড়েছে") to "${drift.usual.roundToInt()} → ${drift.recent.roundToInt()}"
        DriftMeasure.HRV -> tr("HRV down this week", "সপ্তাহে HRV কমেছে") to "${drift.usual.roundToInt()} → ${drift.recent.roundToInt()}"
        DriftMeasure.SLEEP -> tr("Less sleep this week", "সপ্তাহে ঘুম কমেছে") to "${hm(drift.usual.roundToInt())} → ${hm(drift.recent.roundToInt())}"
        DriftMeasure.STEPS -> tr("Fewer steps this week", "সপ্তাহে হাঁটা কমেছে") to "${number(drift.usual.toLong())} → ${number(drift.recent.toLong())}"
    }
    Line(name, values)
}

/** How far one heartbeat carries the person on recorded walks, and which way that is going. */
@Composable
fun WalkFitness(viewModel: HomeViewModel) {
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val result by produceState<WalkTrendResult?>(null, trips) {
        value = WalkTrend.of(today, viewModel.walkEfforts(trips))
    }
    val found = result
    if (found == null) {
        Muted(
            tr(
                "Walking trend: needs ${WalkTrend.MIN_WALKS} recorded walks of 10 minutes or more, with heart rate, in 4 weeks.",
                "হাঁটার ধারা: ৪ সপ্তাহে ১০ মিনিট বা বেশি, হার্ট রেটসহ ${WalkTrend.MIN_WALKS}টা হাঁটা লাগবে।",
            ),
            Modifier.padding(top = 10.dp),
        )
        return
    }
    Line(
        tr("On your walks", "আপনার হাঁটায়"),
        "%.2f m".format(Locale.ENGLISH, found.now),
        sub = tr("covered per heartbeat, ${found.walks} walks", "প্রতি হৃৎস্পন্দনে পথ, ${found.walks}টা হাঁটা"),
    )
    Muted(
        when (found.direction) {
            1 -> tr("Better than the 8 weeks before: the same walking takes fewer heartbeats.", "আগের ৮ সপ্তাহের চেয়ে ভালো: একই হাঁটায় হৃৎস্পন্দন কম লাগছে।")
            -1 -> tr("Lower than the 8 weeks before. Heat, hills, tiredness or less exercise can all do this.", "আগের ৮ সপ্তাহের চেয়ে কম। গরম, উঁচু পথ, ক্লান্তি বা কম ব্যায়াম, যে কোনোটায় হতে পারে।")
            0 -> tr("About the same as the 8 weeks before.", "আগের ৮ সপ্তাহের মতোই।")
            else -> tr("The comparison starts when there are older walks too.", "পুরোনো হাঁটা জমলে তুলনা শুরু হবে।")
        },
    )
}

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
private fun measureTitle(measure: Measure) = when (measure) {
    Measure.RECOVERY -> "Recovery"
    Measure.ASLEEP -> tr("Sleep", "ঘুম")
    Measure.HRV -> "HRV"
    Measure.SLEEP_HR -> tr("Sleeping heart rate", "ঘুমের হার্ট রেট")
    Measure.LOAD -> tr("Load", "লোড")
    Measure.STEPS -> tr("Steps", "পদক্ষেপ")
}

@Composable
private fun measureFigure(measure: Measure, value: Double?): String = when {
    value == null -> "—"
    measure == Measure.ASLEEP -> hm(value.roundToInt())
    measure == Measure.STEPS -> number(value.toLong())
    measure == Measure.LOAD -> decimal(value)
    measure == Measure.RECOVERY -> "${value.roundToInt()}%"
    measure == Measure.HRV -> "${value.roundToInt()} ms"
    else -> "${value.roundToInt()} bpm"
}

/** A month against the one before it, or a year month by month. */
@Composable
fun PeriodReview(days: List<DaySummary>, needMin: Int) {
    val today = LocalDate.now()
    val months = remember(days) { Months.available(days) }
    if (months.isEmpty()) {
        Panel { Muted(tr("Nothing recorded yet.", "এখনো কিছু রেকর্ড হয়নি।")) }
        return
    }
    var yearly by rememberSaveable { mutableStateOf(false) }
    var back by rememberSaveable { mutableIntStateOf(0) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !yearly, onClick = { yearly = false; back = 0 }, label = { Text(tr("Month", "মাস")) })
        FilterChip(selected = yearly, onClick = { yearly = true; back = 0 }, label = { Text(tr("Year", "বছর")) })
    }

    val years = months.map { it.year }.distinct()
    val count = if (yearly) years.size else months.size
    val index = back.coerceIn(0, count - 1)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { back = index + 1 }, enabled = index < count - 1) { Text("‹", fontSize = 22.sp) }
        Text(
            if (yearly) "${years[index]}" else MONTH.format(months[index]),
            Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
        )
        TextButton(onClick = { back = index - 1 }, enabled = index > 0) { Text("›", fontSize = 22.sp) }
    }

    if (yearly) {
        val rows = remember(days, needMin, years[index]) {
            months.filter { it.year == years[index] }.map { Months.of(it, days, needMin, today) }
        }
        rows.forEach { MonthRow(it) }
    } else {
        val month = months[index]
        val stats = remember(days, needMin, month) { Months.of(month, days, needMin, today) }
        val before = remember(days, needMin, month) { Months.of(month.minusMonths(1), days, needMin, today) }
        MonthDetail(stats, before)
    }
    Muted(tr("Averages need at least 3 days with a reading.", "গড়ের জন্য অন্তত ৩ দিনের রিডিং লাগে।"))
}

@Composable
private fun MonthDetail(stats: MonthStats, before: MonthStats) {
    TintCard(Palette.Brand) {
        Muted(tr("${stats.days} days with readings", "${stats.days} দিনের রিডিং আছে"))
        Measure.entries.forEachIndexed { i, measure ->
            if (i > 0) HorizontalDivider(color = Palette.Line)
            val old = before.values[measure]
            Line(
                measureTitle(measure),
                measureFigure(measure, stats.values[measure]),
                sub = old?.let { tr("month before: ${measureFigure(measure, it)}", "আগের মাস: ${measureFigure(measure, it)}") },
            )
        }
    }
    val sleep = stats.longestSleep
    val steps = stats.mostSteps
    if (sleep != null || steps != null) {
        TintCard {
            sleep?.let { Line(tr("Longest sleep", "সবচেয়ে লম্বা ঘুম"), hm(it.asleepMin!!), sub = shortDate(it.date)) }
            steps?.let { Line(tr("Most steps", "সবচেয়ে বেশি হাঁটা"), number(it.steps!!), sub = shortDate(it.date)) }
        }
    }
}

private val DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

private fun shortDate(date: LocalDate) = DATE.format(date)

@Composable
private fun MonthRow(stats: MonthStats) {
    TintCard {
        Text(MONTH.format(stats.month), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Column {
            listOf(Measure.ASLEEP, Measure.RECOVERY, Measure.SLEEP_HR, Measure.STEPS).forEach {
                Line(measureTitle(it), measureFigure(it, stats.values[it]))
            }
        }
    }
}
