package com.abusaeed.rytmo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.Ask
import com.abusaeed.rytmo.domain.AskAnswer
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.Recovery
import com.abusaeed.rytmo.domain.RecoveryScore
import com.abusaeed.rytmo.domain.Topic
import com.abusaeed.rytmo.domain.Wanted
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SHORT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

/**
 * One box for any question. Those about one's own figures are answered at once, on the phone, by
 * matching words; the rest can be taken to the AI coach.
 */
@Composable
fun AskCard(state: HomeState, profile: Profile, notes: Notes, viewModel: HomeViewModel, openCoach: (String) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    var asked by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    fun ask() {
        asked = typed.trim()
        focus.clearFocus()
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        OutlinedTextField(
            typed,
            { typed = it.take(200) },
            Modifier.fillMaxWidth(),
            placeholder = { Text(tr("Ask about your data", "আপনার ডেটা নিয়ে প্রশ্ন করুন"), color = Palette.Muted) },
            trailingIcon = {
                val name = tr("Ask", "জিজ্ঞেস করুন")
                Box(
                    Modifier
                        .padding(end = 6.dp)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Palette.Brand.copy(alpha = if (typed.isBlank()) 0.35f else 1f))
                        .clickable(enabled = typed.isNotBlank(), role = Role.Button, onClick = ::ask)
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) { Chevron(Way.UP, 20.dp, Palette.OnBrand) }
            },
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (typed.isNotBlank()) ask() }),
        )
        if (asked.isNotEmpty()) TintCard { Reply(asked, state.days, profile, notes, viewModel) }
        TextButton(onClick = { openCoach(asked) }) {
            Text(
                if (asked.isEmpty()) tr("Talk with the AI coach ›", "AI কোচের সাথে কথা বলুন ›")
                else tr("Ask the AI coach this ›", "AI কোচকে জিজ্ঞেস করুন ›"),
            )
        }
    }
}

@Composable
private fun Reply(asked: String, days: List<DaySummary>, profile: Profile, notes: Notes, viewModel: HomeViewModel) {
    val query = remember(asked) { Ask.parse(asked, LocalDate.now()) }
    if (query == null) {
        Text(
            tr(
                "The quick answer only knows your figures: sleep, recovery, HRV, heart rate, oxygen, steps, calories, load, stress, water and weight.",
                "চট করে উত্তর শুধু আপনার সংখ্যাগুলোর হয়: ঘুম, রিকভারি, HRV, হার্ট রেট, অক্সিজেন, পদক্ষেপ, ক্যালরি, লোড, স্ট্রেস, পানি, ওজন।",
            ),
            Modifier.padding(top = 8.dp),
            fontSize = 14.sp,
        )
        return
    }

    var stress by remember(asked) { mutableStateOf(emptyMap<LocalDate, Double>()) }
    LaunchedEffect(asked) {
        if (query.topic == Topic.STRESS) {
            val length = query.to.toEpochDay() - query.from.toEpochDay() + 1
            stress = viewModel.stressSince(query.from.minusDays(length))
                .groupBy { it.time.atZone(ZoneId.systemDefault()).toLocalDate() }
                .mapValues { (_, list) -> list.map { it.value }.average() }
        }
    }

    fun column(pick: (DaySummary) -> Double?): Map<LocalDate, Double> =
        days.mapNotNull { day -> pick(day)?.let { day.date to it } }.toMap()
    fun logged(type: String, combine: (List<Double>) -> Double): Map<LocalDate, Double> =
        notes.logs.filter { it.type == type }.sortedBy { it.time }
            .groupBy { Instant.ofEpochMilli(it.time).atZone(ZoneId.systemDefault()).toLocalDate() }
            .mapValues { (_, list) -> combine(list.map { it.value }) }

    val series = when (query.topic) {
        Topic.SLEEP -> column { it.asleepMin?.toDouble() }
        Topic.DEEP -> column { it.deepMin?.toDouble() }
        Topic.REM -> column { it.remMin?.toDouble() }
        Topic.RECOVERY -> column { (RecoveryScore.compute(it.date, days, profile.sleepNeedMin) as? Recovery.Ready)?.score?.toDouble() }
        Topic.HRV -> column { it.hrvMs }
        Topic.HEART -> column { it.sleepHr }
        Topic.SPO2 -> column { it.spo2 }
        Topic.STEPS -> column { it.steps?.toDouble() }
        Topic.CALORIES -> column { it.activeKcal }
        Topic.LOAD -> column { it.load }
        Topic.STRESS -> stress
        Topic.WATER -> logged("water") { it.sum() }
        Topic.WEIGHT -> logged("weight") { it.last() }
    }
    Said(Ask.answer(query, series))
}

@Composable
private fun Said(answer: AskAnswer) {
    val query = answer.question
    val name = when (query.topic) {
        Topic.SLEEP -> tr("Sleep", "ঘুম")
        Topic.DEEP -> tr("Deep sleep", "গভীর ঘুম")
        Topic.REM -> tr("REM sleep", "REM ঘুম")
        Topic.RECOVERY -> tr("Recovery", "রিকভারি")
        Topic.HRV -> "HRV"
        Topic.HEART -> tr("Sleeping heart rate", "ঘুমের হার্ট রেট")
        Topic.SPO2 -> tr("Blood oxygen", "রক্তে অক্সিজেন")
        Topic.STEPS -> tr("Steps", "পদক্ষেপ")
        Topic.CALORIES -> tr("Active calories", "অ্যাক্টিভ ক্যালরি")
        Topic.LOAD -> tr("Load", "লোড")
        Topic.STRESS -> "Stress"
        Topic.WATER -> tr("Water", "পানি")
        Topic.WEIGHT -> tr("Weight", "ওজন")
    }
    val today = LocalDate.now()
    fun dayText(date: LocalDate) = SHORT.format(date)
    val period = when {
        query.from != query.to -> "${dayText(query.from)} – ${dayText(query.to)}"
        query.from == today -> tr("today", "আজ")
        query.from == today.minusDays(1) -> tr("yesterday", "গতকাল")
        else -> dayText(query.from)
    }

    val value = answer.value
    val main = when {
        value == null -> tr("No data for that time.", "ওই সময়ের কোনো ডেটা নেই।")
        else -> amountText(query.topic, value)
    }
    val what = when {
        value == null -> null
        query.wanted == Wanted.BEST -> tr("Best day", "সবচেয়ে ভালো দিন")
        query.wanted == Wanted.WORST -> tr("Weakest day", "সবচেয়ে খারাপ দিন")
        answer.wanted == Wanted.HIGHEST -> tr("Highest day", "সবচেয়ে বেশি")
        answer.wanted == Wanted.LOWEST -> tr("Lowest day", "সবচেয়ে কম")
        answer.wanted == Wanted.TOTAL -> tr("Total", "মোট")
        query.from != query.to -> tr("Average", "গড়")
        else -> null
    }

    Text(
        "$name · $period",
        Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
        color = Palette.Muted, fontSize = 13.sp,
    )
    Text(main, fontFamily = NumberFont, fontWeight = FontWeight.Bold, fontSize = if (value == null) 15.sp else 28.sp, color = Palette.Brand)
    if (value == null) return
    if (what != null) Muted(answer.on?.let { "$what: ${dayText(it)}" } ?: what)

    if (answer.wanted == Wanted.COMPARE) {
        val before = answer.before
        if (before == null) {
            Muted(tr("Nothing from the time before to compare with.", "আগের সময়ের ডেটা নেই, তাই তুলনা হলো না।"))
        } else {
            val change = value - before
            val by = amountText(query.topic, abs(change))
            Text(
                when {
                    by == amountText(query.topic, 0.0) -> tr("About the same as before.", "আগের মতোই আছে।")
                    change > 0 -> tr("$by more than before (${amountText(query.topic, before)}).", "আগের চেয়ে $by বেশি (আগে ${amountText(query.topic, before)})।")
                    else -> tr("$by less than before (${amountText(query.topic, before)}).", "আগের চেয়ে $by কম (আগে ${amountText(query.topic, before)})।")
                },
                fontSize = 14.sp,
            )
        }
    }
    if (query.from != query.to) {
        Muted(tr("From ${answer.days} days with data.", "${answer.days} দিনের ডেটা থেকে।"))
    }
}

@Composable
private fun amountText(topic: Topic, value: Double): String {
    val prefs = LocalPrefs.current
    return when (topic) {
        Topic.SLEEP, Topic.DEEP, Topic.REM -> hm(value.roundToInt())
        Topic.RECOVERY -> "${value.roundToInt()}%"
        Topic.HRV -> "${value.roundToInt()} ms"
        Topic.HEART -> "${value.roundToInt()} bpm"
        Topic.SPO2 -> "${value.roundToInt()}%"
        Topic.STEPS -> number(value.roundToInt().toLong())
        Topic.CALORIES -> energyText(value, prefs.energyUnit)
        Topic.LOAD -> decimal(value)
        Topic.STRESS -> "${value.roundToInt()}"
        Topic.WATER -> "${value.roundToInt()} ml"
        Topic.WEIGHT -> weightText(value, prefs.weightUnit)
    }
}
