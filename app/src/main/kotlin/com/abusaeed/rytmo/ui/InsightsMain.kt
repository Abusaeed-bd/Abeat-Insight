package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.Change
import com.abusaeed.rytmo.domain.Compare
import com.abusaeed.rytmo.domain.Feel
import com.abusaeed.rytmo.domain.Measure
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val DAY = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
private val SHORT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

@Composable
fun InsightsMain(
    state: HomeState,
    profile: Profile,
    notes: Notes,
    viewModel: HomeViewModel,
    place: InsightsPlace,
    move: (InsightsPlace) -> Unit,
    openCoach: (String) -> Unit,
) {
    val changes = remember(state.days, place.length, profile.sleepNeedMin) {
        Compare.windows(LocalDate.now(), state.days, place.length, profile.sleepNeedMin)
    }
    Rise(0) { CoachNote(changes, place.length, notes, viewModel, openCoach) }
    Rise(1) { AskCard(state, profile, notes, viewModel, openCoach) }
    LengthSwitch(place.length) { move(place.copy(length = it)) }
    Rise(2) {
        Column(Modifier.fillMaxWidth().card().padding(horizontal = 16.dp, vertical = 2.dp)) {
            changes.forEachIndexed { i, change ->
                if (i > 0) HorizontalDivider(color = Palette.Line)
                ChangeRow(change, place.length) { move(place.copy(view = InsightsView.DETAIL, measure = change.measure)) }
            }
        }
    }
    Muted(tr("Each number is the average, against the time just before. Tap a line for its graph.", "প্রতিটা সংখ্যা গড়, ঠিক আগের সময়ের সাথে তুলনা। গ্রাফ দেখতে লাইনে চাপ দিন।"))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Door(tr("Your body", "আপনার শরীর"), Modifier.weight(1f)) { move(place.copy(view = InsightsView.BODY)) }
        Door(tr("Habits & log", "অভ্যাস ও লগ"), Modifier.weight(1f)) { move(place.copy(view = InsightsView.HABITS)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Door(tr("Months and years", "মাস ও বছর"), Modifier.weight(1f)) { move(place.copy(view = InsightsView.REVIEW)) }
        Door(tr("Reports and sharing", "রিপোর্ট ও শেয়ার"), Modifier.weight(1f)) { move(place.copy(view = InsightsView.REPORT)) }
    }
}

@Composable
private fun Door(name: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 64.dp).card(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** What stands out, in a sentence, and one tap on how the person feels. */
@Composable
private fun CoachNote(changes: List<Change>, length: Int, notes: Notes, viewModel: HomeViewModel, openCoach: (String) -> Unit) {
    val said = notes.feelings()[LocalDate.now()]
    var changing by rememberSaveable { mutableStateOf(false) }
    TintCard(Palette.Brand) {
        Text(tr("Your coach", "আপনার কোচ"), color = Palette.Brand, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(finding(changes, length), Modifier.padding(top = 8.dp), fontSize = 17.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
        if (said == null || changing) {
            Muted(tr("How do you feel today?", "আজ কেমন লাগছে?"), Modifier.padding(top = 8.dp))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // On the same 1 to 5 scale as the question on Today.
                listOf(4 to tr("Good", "ভালো"), 3 to tr("So-so", "মোটামুটি"), 2 to tr("Tired", "ক্লান্ত")).forEach { (rating, word) ->
                    OutlinedButton(
                        onClick = {
                            viewModel.setFeel(rating)
                            changing = false
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(word, maxLines = 1) }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Muted(
                    tr(
                        "You said today: $said out of 5. It is compared with Recovery after ${Feel.REQUIRED_DAYS} days.",
                        "আজ বলেছেন: ৫-এর মধ্যে $said। ${Feel.REQUIRED_DAYS} দিন হলে Recovery-র সাথে মিলিয়ে দেখা হবে।",
                    ),
                    Modifier.weight(1f),
                )
                TextButton(onClick = { changing = true }) { Text(tr("Change", "বদলান")) }
            }
        }
        TextButton(onClick = { openCoach("") }) { Text(tr("Talk with the AI coach ›", "AI কোচের সাথে কথা বলুন ›")) }
    }
}

@Composable
private fun periodName(length: Int) = when (length) {
    7 -> tr("the week before", "আগের সপ্তাহের")
    30 -> tr("the month before", "আগের মাসের")
    else -> tr("the 3 months before", "আগের ৩ মাসের")
}

/** Only what has enough days on both sides is spoken of. */
@Composable
private fun finding(changes: List<Change>, length: Int): String {
    val judged = changes.mapNotNull { change -> Compare.direction(change)?.let { change.measure to it } }.toMap()
    if (judged.isEmpty()) {
        return tr(
            "There are not enough days yet to compare. Keep wearing the band.",
            "তুলনা করার মতো যথেষ্ট দিন এখনো হয়নি। ব্যান্ড পরে থাকুন।",
        )
    }
    @Composable
    fun names(direction: Int) = judged.filterValues { it == direction }.keys.map { measureName(it) }.joinToString(", ")
    val lower = names(-1)
    val higher = names(1)
    val than = periodName(length)
    if (lower.isEmpty() && higher.isEmpty()) {
        return tr("Much the same as $than.", "$than মতোই আছে।")
    }
    return listOfNotNull(
        lower.takeIf { it.isNotEmpty() }?.let { tr("Lower than $than: $it.", "$than চেয়ে কম: $it।") },
        higher.takeIf { it.isNotEmpty() }?.let { tr("Higher than $than: $it.", "$than চেয়ে বেশি: $it।") },
    ).joinToString(" ")
}

@Composable
private fun LengthSwitch(length: Int, choose: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().card(RoundedCornerShape(14.dp)).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(7 to tr("Week", "সপ্তাহ"), 30 to tr("Month", "মাস"), 90 to tr("3 months", "৩ মাস")).forEach { (days, name) ->
            val on = days == length
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) Palette.Brand else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { if (!on) choose(days) },
                contentAlignment = Alignment.Center,
            ) {
                Text(name, color = if (on) Palette.OnBrand else Palette.Muted, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

/** Green or amber only where one direction is plainly better. */
private fun directionColor(measure: Measure, direction: Int?): Color {
    if (direction == null || direction == 0) return Palette.Muted
    val better = when (measure) {
        Measure.RECOVERY, Measure.ASLEEP, Measure.HRV -> direction > 0
        Measure.SLEEP_HR -> direction < 0
        Measure.LOAD, Measure.STEPS -> return Palette.Ink
    }
    return if (better) Palette.Good else Palette.Warn
}

@Composable
private fun ChangeRow(change: Change, length: Int, onClick: () -> Unit) {
    val direction = Compare.direction(change)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(measureName(change.measure), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            val before = change.before
            Muted(
                if (before == null) {
                    tr(
                        "before: ${change.beforeDays} of ${Compare.minimum(length)} days needed",
                        "আগে: ${Compare.minimum(length)} দিন লাগে, আছে ${change.beforeDays}",
                    )
                } else {
                    val value = measureValue(change.measure, before)
                    // An average of only a few days is said to be one.
                    val few = change.beforeDays < length / 2
                    if (few) tr("before $value (${change.beforeDays} days)", "আগে $value (${change.beforeDays} দিন)") else tr("before $value", "আগে $value")
                },
            )
        }
        Text(change.now?.let { measureValue(change.measure, it) } ?: "—", fontFamily = NumberFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp)
        Text(
            when (direction) {
                null -> ""
                0 -> tr("about same", "প্রায় একই")
                1 -> tr("▲ higher", "▲ বেশি")
                else -> tr("▼ lower", "▼ কম")
            },
            Modifier.widthIn(min = 78.dp),
            color = directionColor(change.measure, direction),
            fontSize = 13.sp,
            fontWeight = if (direction == 0) FontWeight.Normal else FontWeight.Bold,
            textAlign = TextAlign.End,
        )
    }
}

/** One measure day by day, what it shows in words, and where the number comes from. */
@Composable
fun Detail(state: HomeState, profile: Profile, place: InsightsPlace, move: (InsightsPlace) -> Unit) {
    val measure = place.measure
    val daily = remember(state.days, measure, place.length, profile.sleepNeedMin) {
        Compare.daily(LocalDate.now(), state.days, measure, place.length, profile.sleepNeedMin)
    }
    val values = daily.map { it.second }
    val known = daily.mapNotNull { (date, value) -> value?.let { date to it } }
    val color = when (measure) {
        Measure.RECOVERY -> Palette.Good
        Measure.ASLEEP -> Palette.Sleep
        Measure.HRV -> Palette.Hrv
        Measure.SLEEP_HR -> Palette.Heart
        Measure.LOAD -> Palette.MoveDeep
        Measure.STEPS -> Palette.Move
    }
    val name = measureName(measure)
    Title(name)
    LengthSwitch(place.length) { move(place.copy(length = it)) }

    TintCard {
        Row(verticalAlignment = Alignment.Bottom) {
            BigValue(if (known.isEmpty()) "—" else measureValue(measure, known.map { it.second }.average()), size = 36)
            Muted(tr("  average, last ${place.length} days", "  গড়, শেষ ${place.length} দিন"), Modifier.padding(bottom = 6.dp))
        }
        if (known.isEmpty()) {
            Muted(tr("No data for these days.", "এই দিনগুলোর ডেটা নেই।"))
        } else {
            // One name under each day of a week, otherwise every seventh or thirtieth.
            val step = if (place.length <= 7) 1 else if (place.length <= 30) 7 else 30
            val labels = daily.mapIndexed { i, (date, _) ->
                if ((daily.size - 1 - i) % step != 0) "" else if (step == 30) SHORT_DAY.format(date) else date.dayOfMonth.toString()
            }
            // Sleep is drawn in hours, so the bars are not labelled with hundreds of minutes.
            val shown = if (measure == Measure.ASLEEP) values.map { it?.div(60.0) } else values
            val text = known.associate { it.first to measureValue(measure, it.second) }
            val none = tr("no data", "ডেটা নেই")
            BarChart(
                shown, labels, color, name, showValues = place.length <= 7,
                // Recovery keeps its status colours, day by day.
                colors = if (measure == Measure.RECOVERY) values.map { value ->
                    value?.let {
                        when {
                            it >= 67 -> Palette.Good
                            it >= 34 -> Palette.Warn
                            else -> Palette.Bad
                        }
                    } ?: Palette.Line
                } else null,
                format = { if (measure == Measure.ASLEEP || measure == Measure.LOAD) decimal(it) else it.roundToInt().toString() },
                detail = { i -> "${DAY.format(daily[i].first)} · ${text[daily[i].first] ?: none}" },
            )
        }
        Muted(tr("A missing day stays empty. It is not counted as zero.", "যে দিনের ডেটা নেই সেটা ফাঁকা থাকে, শূন্য ধরা হয় না।"))
        if (measure == Measure.LOAD || measure == Measure.STEPS) {
            Muted(tr("Today is not counted until it is over.", "আজকের দিন শেষ না হওয়া পর্যন্ত ধরা হয় না।"))
        }
    }

    if (known.isNotEmpty()) {
        TintCard {
            Text(tr("In simple words", "সহজ কথায়"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            val highest = known.maxBy { it.second }
            val lowest = known.minBy { it.second }
            val count = known.size
            val words = if (measure == Measure.RECOVERY) {
                val good = known.count { it.second >= 67 }
                val low = known.count { it.second < 34 }
                val middle = count - good - low
                tr(
                    "Days with a score: $count. Good (67 or more): $good, middle (34–66): $middle, low: $low. The lowest was ${DAY.format(lowest.first)}, ${lowest.second.roundToInt()}.",
                    "স্কোর আছে $count দিনের। ভালো (৬৭ বা বেশি): $good, মাঝারি (৩৪–৬৬): $middle, কম: $low। সবচেয়ে কম ${DAY.format(lowest.first)}, ${lowest.second.roundToInt()}।",
                )
            } else {
                val top = measureValue(measure, highest.second)
                val bottom = measureValue(measure, lowest.second)
                tr(
                    "Days with data: $count of ${place.length}. Highest: ${DAY.format(highest.first)}, $top. Lowest: ${DAY.format(lowest.first)}, $bottom.",
                    "${place.length} দিনের মধ্যে ডেটা আছে $count দিনের। সবচেয়ে বেশি ${DAY.format(highest.first)}, $top। সবচেয়ে কম ${DAY.format(lowest.first)}, $bottom।",
                )
            }
            Muted(words, Modifier.padding(top = 8.dp))
        }
    }

    TintCard {
        Text(tr("How it is worked out", "কীভাবে হিসাব হয়"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        if (measure == Measure.RECOVERY) {
            Line(tr("HRV while asleep", "ঘুমের সময়ের HRV"), "40%")
            Line(tr("Sleeping heart rate", "ঘুমের হার্ট রেট"), "30%")
            Line(tr("Sleep", "ঘুম"), "30%")
            Muted(tr("Compared with your own last 28 days.", "আপনার নিজের শেষ ২৮ দিনের সাথে মিলিয়ে।"))
        } else {
            Muted(
                when (measure) {
                    Measure.ASLEEP -> tr("Time asleep in the night’s sleep, as the band recorded it.", "রাতের ঘুমে যতক্ষণ ঘুমিয়েছেন, ব্যান্ড যেমন লিখেছে।")
                    Measure.HRV -> tr("The average gap-to-gap change of your heartbeat while asleep. Compare it with yourself, not with others.", "ঘুমের সময় হৃদস্পন্দনের ফাঁকের ওঠানামার গড়। নিজের সাথে মেলান, অন্যের সাথে নয়।")
                    Measure.SLEEP_HR -> tr("Your heart rate while asleep, from the band’s readings.", "ঘুমের সময় আপনার হার্ট রেট, ব্যান্ডের রিডিং থেকে।")
                    Measure.LOAD -> tr("A 0 to 21 number for how hard the day was on your heart.", "দিনটা হার্টের ওপর কতটা চাপ ছিল, ০ থেকে ২১।")
                    else -> tr("Steps counted through the day.", "সারাদিনের গোনা পদক্ষেপ।")
                },
                Modifier.padding(top = 8.dp),
            )
        }
    }
}
