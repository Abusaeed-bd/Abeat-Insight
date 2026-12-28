package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.data.LogEntity
import com.abusaeed.rytmo.data.TripEntity
import com.abusaeed.rytmo.domain.DayData
import com.abusaeed.rytmo.domain.DayEvent
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.DayTimeline
import com.abusaeed.rytmo.domain.EventKind
import com.abusaeed.rytmo.domain.Feel
import com.abusaeed.rytmo.domain.Load
import com.abusaeed.rytmo.domain.Sample
import com.abusaeed.rytmo.domain.Sources
import com.abusaeed.rytmo.domain.DataType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** Everything known about the day, gathered into one list. */
fun dayEvents(
    date: LocalDate,
    zone: ZoneId,
    day: DaySummary?,
    today: DayData?,
    heart: List<Sample>,
    maxHr: Double?,
    restHr: Double?,
    trips: List<TripEntity>,
    logs: List<LogEntity>,
): List<DayEvent> {
    val events = mutableListOf<DayEvent>()
    val bed = day?.bedTime
    val wake = day?.wakeTime
    if (bed != null && wake != null) events += DayEvent(EventKind.SLEEP, bed, wake, day.asleepMin?.toDouble())
    Sources.preferred(today?.readings?.get(DataType.EXERCISE).orEmpty()).forEach {
        events += DayEvent(EventKind.EXERCISE, it.time, it.time.plusSeconds((it.value * 60).toLong()), it.value)
    }
    trips.forEach {
        events += DayEvent(EventKind.TRIP, Instant.ofEpochMilli(it.startTime), Instant.ofEpochMilli(it.endTime), it.metres, it.kind)
    }
    if (maxHr != null && restHr != null) {
        Load.activePeriods(heart, maxHr, restHr).forEach {
            events += DayEvent(EventKind.RAISED_HEART, it.start, it.end, it.averageHr.toDouble())
        }
    }
    logs.forEach {
        val kind = when (it.type) {
            "water" -> EventKind.WATER
            "food" -> EventKind.FOOD
            "weight" -> EventKind.WEIGHT
            Feel.TYPE -> EventKind.FEEL
            else -> null
        } ?: return@forEach
        events += DayEvent(kind, Instant.ofEpochMilli(it.time), value = it.value)
    }
    return DayTimeline.order(date, zone, events)
}

@Composable
fun TimelineList(events: List<DayEvent>) {
    val prefs = LocalPrefs.current
    if (events.isEmpty()) {
        Muted(tr("Nothing recorded on this day yet.", "এই দিনের এখনো কিছু রেকর্ড হয়নি।"))
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        events.forEach { event ->
            val value = event.value
            val (name, detail, color) = when (event.kind) {
                EventKind.SLEEP -> Triple(tr("Sleep", "ঘুম"), value?.let { hm(it.roundToInt()) }.orEmpty(), Palette.Sleep)
                EventKind.TRIP -> Triple(tripName(event.label), value?.let { distanceText(it, prefs.distanceUnit) }.orEmpty(), Palette.Move)
                EventKind.EXERCISE -> Triple(tr("Exercise", "ব্যায়াম"), value?.let { hm(it.roundToInt()) }.orEmpty(), Palette.MoveDeep)
                EventKind.RAISED_HEART -> Triple(tr("Heart rate raised", "হার্ট রেট বেশি"), value?.let { "${it.roundToInt()} bpm" }.orEmpty(), Palette.Heart)
                EventKind.WATER -> Triple(tr("Water", "পানি"), value?.let { "${it.roundToInt()} ml" }.orEmpty(), Palette.Oxygen)
                EventKind.FOOD -> Triple(tr("Food", "খাবার"), value?.let { energyText(it, prefs.energyUnit) }.orEmpty(), Palette.Energy)
                EventKind.WEIGHT -> Triple(tr("Weight", "ওজন"), value?.let { weightText(it, prefs.weightUnit) }.orEmpty(), Palette.Brand)
                EventKind.FEEL -> Triple(tr("How you felt", "কেমন লাগছিল"), value?.let { "${it.roundToInt()} / 5" }.orEmpty(), Palette.Good)
            }
            TimelineRow(event, name, detail, color)
        }
    }
}

@Composable
private fun TimelineRow(event: DayEvent, name: String, detail: String, color: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(clock(event.start), Modifier.width(74.dp), color = Palette.Muted, fontSize = 13.sp, maxLines = 1)
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            event.end?.let { Muted(tr("until ${clock(it)}", "${clock(it)} পর্যন্ত")) }
        }
        Text(detail, fontFamily = NumberFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
