package com.abusaeed.rytmo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.DriftMeasure
import com.abusaeed.rytmo.domain.Drifts
import com.abusaeed.rytmo.domain.Measure
import com.abusaeed.rytmo.domain.Week
import com.abusaeed.rytmo.domain.WeekFigure
import java.time.Instant
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.LoadTarget
import com.abusaeed.rytmo.domain.Band
import com.abusaeed.rytmo.domain.DataType
import com.abusaeed.rytmo.domain.DayDetail
import com.abusaeed.rytmo.domain.HealthMonitor
import com.abusaeed.rytmo.domain.Input
import com.abusaeed.rytmo.domain.Recovery
import com.abusaeed.rytmo.domain.RecoveryScore
import com.abusaeed.rytmo.domain.ReplyAction
import com.abusaeed.rytmo.domain.SleepAnalysis
import com.abusaeed.rytmo.domain.Sources
import com.abusaeed.rytmo.domain.Vital
import com.abusaeed.rytmo.domain.VitalStatus
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun TodayScreen(
    state: HomeState,
    profile: Profile,
    notes: Notes,
    privacy: Privacy,
    viewModel: HomeViewModel,
    open: (Tab) -> Unit,
    openBand: () -> Unit,
    openUpdate: () -> Unit,
    openReport: () -> Unit,
    openMeasure: (Measure) -> Unit,
) {
    val date = LocalDay.current
    val zone = ZoneId.systemDefault()
    val day = state.days.on(date)
    val today = state.today
    val recovery = RecoveryScore.compute(date, state.days, profile.sleepNeedMin)
    val sleepScore = day?.let { SleepAnalysis.score(it, profile.sleepNeedMin) }
    val heart = Sources.preferred(today?.readings?.get(DataType.HEART_RATE).orEmpty())

    if (privacy.askAboutBackup) BackupQuestion(viewModel)

    // One clock for the ring, the numbers and the bars. A tap on the ring runs it again.
    var replay by remember { mutableIntStateOf(0) }
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(replay) {
        entrance.snapTo(0f)
        entrance.animateTo(1f, tween(1600, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
    }
    val p = entrance.value
    fun up(value: Int) = (value * p).roundToInt()

    val target = LoadTarget.daily(date, state.days, profile.sleepNeedMin)
    var why by rememberSaveable { mutableStateOf(false) }
    val asleep = day?.asleepMin

    LocalPrefs.current.fast?.let { fast -> Rise(1) { RamadanCard(fast, notes, viewModel) } }

    val dialName = tr("Draw it again", "আবার আঁকুন")
    Rise(0) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            RecoveryDial(recovery, p, Modifier.clip(CardShape).clickable(onClickLabel = dialName) { replay++ })
        }
    }
    Rise(1) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(headline(recovery), fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 25.sp, lineHeight = 30.sp)
                Text(todaysAdvice(state, profile, notes, recovery), fontSize = 15.sp, lineHeight = 21.sp)
            }
            PillButton(if (why) tr("Close", "বন্ধ") else tr("See why", "কেন, দেখুন"), { why = !why })
        }
    }
    Rise(2, Modifier.bleed()) { RecoveryWave(recovery, date, state.days, profile.sleepNeedMin, p, Modifier.padding(top = 6.dp)) }
    val felt = notes.feelings()[LocalDate.now()] != null
    if (why) {
        RecoveryExplained(recovery, state, profile)
        if (felt) FeelCard(state, profile, notes, viewModel)
    }

    if (asleep == null || heart.isEmpty()) ReadNowCard(viewModel, state, openBand)
    UpdateLine(viewModel.updates, openUpdate)

    if (privacy.backupTooBig) {
        Panel {
            Heading(tr("Backup is not being taken", "Backup হচ্ছে না"))
            Muted(
                tr(
                    "There is now more data than Android’s automatic backup takes. Save a backup file in Settings.",
                    "ডেটা Android-এর স্বয়ংক্রিয় backup-এর সীমা পেরিয়ে গেছে। Settings থেকে backup ফাইল সেভ করুন।",
                ),
            )
        }
    }

    val energy = run {
        val wake = day?.wakeTime
        val sleepHr = day?.sleepHr
        val start = when {
            recovery is Recovery.Ready && sleepScore != null -> (recovery.score + sleepScore.score) / 2
            else -> sleepScore?.score
        }
        if (wake == null || sleepHr == null || start == null) null
        else DayDetail.energy(start, sleepHr, wake, heart)
    }
    val latestHeart = heart.maxByOrNull { it.time }
    val oxygenToday = Sources.preferred(today?.readings?.get(DataType.SPO2).orEmpty())
    val latestOxygen = oxygenToday.maxByOrNull { it.time }
    val oxygen = latestOxygen?.value ?: day?.spo2
    val none = tr("No reading", "রিডিং নেই")

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Rise(3, Modifier.weight(1f)) {
            SmallDial(
                tr("Sleep", "ঘুম"), sleepScore?.let { up(it.score).toString() } ?: "—", asleep?.let { hm(it) } ?: none,
                (sleepScore?.score ?: 0) / 100f * p, Modifier.fillMaxWidth(),
            ) { open(Tab.SLEEP) }
        }
        Rise(4, Modifier.weight(1f)) {
            val load = day?.load
            // Half as long again as the goal, so that the goal is easy to see on the ring.
            val full = maxOf((target?.high ?: 5.0) * 1.5, load ?: 0.0)
            SmallDial(
                tr("Load", "লোড"), load?.let { decimal(it * p) } ?: "—",
                when {
                    profile.age == 0 -> tr("Add birth date", "জন্ম তারিখ দিন")
                    target == null -> tr("of 21", "২১-এর মধ্যে")
                    else -> tr("goal ${decimal(target.low)}–${decimal(target.high)}", "লক্ষ্য ${decimal(target.low)}–${decimal(target.high)}")
                },
                ((load ?: 0.0) / full).toFloat() * p, Modifier.fillMaxWidth(),
                goal = target?.let { (it.low / full).toFloat()..(it.high / full).toFloat() },
            ) { open(Tab.ACTIVITY) }
        }
        Rise(5, Modifier.weight(1f)) {
            val steps = day?.steps
            val goal = profile.stepGoal
            SmallDial(
                tr("Steps", "পদক্ষেপ"), steps?.let { number((it * p).roundToLong()) } ?: "—",
                when {
                    steps == null -> none
                    steps >= goal -> tr("goal reached", "লক্ষ্য পূরণ")
                    else -> tr("${number(goal - steps)} to go", "আর ${number(goal - steps)}")
                },
                (steps ?: 0L) / goal.coerceAtLeast(1).toFloat() * p, Modifier.fillMaxWidth(),
            ) { open(Tab.ACTIVITY) }
        }
    }

    // Each small line runs from midnight to now, so a gap in it is a time with no reading.
    val lines = remember(state.today, state.days, date) {
        val midnight = date.atStartOfDay(zone).toInstant()
        val now = Instant.now()
        listOf(
            heart.map { it.time to it.value },
            oxygenToday.map { it.time to it.value },
            energy.orEmpty().map { it.first to it.second.toDouble() },
        ).map { Week.pieces(it, midnight, now, 36) }
    }
    var aboutEnergy by rememberSaveable { mutableStateOf(false) }
    Rise(6) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            HorizontalDivider(color = Palette.Line)
            val bpm = latestHeart?.value?.roundToInt()
            ReadingRow(
                tr("Heart rate", "হার্ট রেট"), latestHeart?.let { clock(it.time) } ?: none, bpm?.let { up(it).toString() } ?: "—",
                if (bpm == null) "" else "bpm", lines[0], Palette.Heart,
            ) {
                BodyReading.picked = BodyReading.HEART
                open(Tab.BODY)
            }
            HorizontalDivider(color = Palette.Line)
            val percent = oxygen?.roundToInt()
            ReadingRow(
                tr("Oxygen", "অক্সিজেন"),
                latestOxygen?.let { clock(it.time) } ?: if (percent != null) tr("last night", "গত রাতে") else none,
                percent?.let { up(it).toString() } ?: "—", if (percent == null) "" else "%",
                lines[1], Palette.Oxygen,
            ) {
                BodyReading.picked = BodyReading.OXYGEN
                open(Tab.BODY)
            }
            HorizontalDivider(color = Palette.Line)
            val left = energy?.last()?.second
            ReadingRow(
                tr("Energy", "এনার্জি"), if (left == null) none else tr("estimate", "আনুমানিক"), left?.let { up(it).toString() } ?: "—", "",
                lines[2], Palette.Energy,
            ) { aboutEnergy = !aboutEnergy }
            if (aboutEnergy) {
                Muted(
                    energy?.let {
                        tr(
                            "Energy is an estimate from your sleep, Recovery and heart rate. It started the day at ${it.first().second}.",
                            "এনার্জি আপনার ঘুম, রিকভারি আর হার্ট রেট থেকে আনুমানিক। দিন শুরু হয়েছে ${it.first().second} দিয়ে।",
                        )
                    } ?: tr("Energy needs last night’s sleep with the band.", "এনার্জির জন্য গত রাতে ব্যান্ড পরে ঘুমাতে হবে।"),
                    Modifier.padding(bottom = 8.dp),
                )
            }
            HorizontalDivider(color = Palette.Line)
        }
    }

    LastWeek(state.days, date, zone, profile, p, open, openMeasure)

    // One question at a time: how the person feels first, then the coach's.
    val context = LocalContext.current
    if (!felt) {
        Rise(8) { FeelCard(state, profile, notes, viewModel) }
    } else {
        Rise(8) {
            QuestionCard(state, profile, notes, viewModel) { action ->
                when (action) {
                    ReplyAction.REPORT -> openReport()
                    ReplyAction.BREATHE -> {
                        Folds.set(context, "activity.more", true)
                        Folds.set(context, "breathe", true)
                        open(Tab.ACTIVITY)
                    }
                    ReplyAction.WEIGH -> {
                        Folds.set(context, "measures", true)
                        open(Tab.BODY)
                    }
                    ReplyAction.BAND -> openBand()
                    else -> Unit
                }
            }
        }
    }

}

/**
 * The last seven days in six cards. They hold averages and what is usual for the person, never the
 * day's own numbers, which stand above.
 */
@Composable
private fun LastWeek(
    days: List<DaySummary>, date: LocalDate, zone: ZoneId, profile: Profile, grow: Float, open: (Tab) -> Unit, openMeasure: (Measure) -> Unit,
) {
    val need = profile.sleepNeedMin
    val week = remember(days, date, need) {
        listOf(Measure.ASLEEP, Measure.LOAD, Measure.STEPS, Measure.SLEEP_HR, Measure.HRV).associateWith { Week.figure(date, days, it, need) }
    }
    val bed = remember(days, date) { Week.bedtimes(date, days, zone) }
    val drifts = remember(days, date) { Drifts.of(date, days) }
    // Several changes at once come with advice; one alone is said on its card.
    if (drifts.size > 1) Rise(7) { DriftCard(drifts) }

    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp)) {
        Text(tr("Last 7 days", "শেষ ৭ দিন"), Modifier.weight(1f).alignByBaseline(), fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 18.sp)
        Muted(tr("average", "গড়"), Modifier.alignByBaseline())
    }
    val few = tr("too few days", "দিন কম")
    fun color(measure: DriftMeasure) = if (drifts.any { it.measure == measure }) Palette.Warn else Palette.Muted

    @Composable
    fun usual(figure: WeekFigure, text: (Double) -> String) =
        if (figure.average == null) few else figure.usual?.let { tr("usual ${text(it)}", "সাধারণত ${text(it)}") } ?: ""

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        val sleep = week.getValue(Measure.ASLEEP)
        WeekCard(
            tr("Sleep", "ঘুম"), sleep.average?.let { hm(it.roundToInt()) } ?: "—", tr("need ${hm(need)}", "দরকার ${hm(need)}"),
            Modifier.weight(1f), subColor = color(DriftMeasure.SLEEP), onClick = { openMeasure(Measure.ASLEEP) },
        ) { MiniBars(sleep.days, Palette.Sleep, grow, it) }
        val load = week.getValue(Measure.LOAD)
        WeekCard(
            tr("Load", "লোড"), load.average?.let { decimal(it) } ?: "—", usual(load) { decimal(it) },
            Modifier.weight(1f), onClick = { openMeasure(Measure.LOAD) },
        ) { MiniBars(load.days, Palette.MoveDeep, grow, it) }
        val steps = week.getValue(Measure.STEPS)
        WeekCard(
            tr("Steps", "পদক্ষেপ"), steps.average?.let { number(it.roundToLong()) } ?: "—",
            tr("goal ${number(profile.stepGoal.toLong())}", "লক্ষ্য ${number(profile.stepGoal.toLong())}"),
            Modifier.weight(1f), subColor = color(DriftMeasure.STEPS), onClick = { openMeasure(Measure.STEPS) },
        ) { MiniBars(steps.days, Palette.Move, grow, it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        val pulse = week.getValue(Measure.SLEEP_HR)
        val up = drifts.firstOrNull { it.measure == DriftMeasure.SLEEP_HR }
        WeekCard(
            tr("Sleeping HR", "ঘুমের HR"), pulse.average?.roundToInt()?.toString() ?: "—",
            up?.let { tr("up from ${it.usual.roundToInt()}", "আগে ছিল ${it.usual.roundToInt()}") } ?: usual(pulse) { "${it.roundToInt()}" },
            Modifier.weight(1f), unit = if (pulse.average == null) "" else "bpm", subColor = color(DriftMeasure.SLEEP_HR),
            onClick = { openMeasure(Measure.SLEEP_HR) },
        ) { MiniLine(pulse.days, Palette.Heart, it) }
        val hrv = week.getValue(Measure.HRV)
        WeekCard(
            "HRV", hrv.average?.roundToInt()?.toString() ?: "—", usual(hrv) { "${it.roundToInt()}" },
            Modifier.weight(1f), unit = if (hrv.average == null) "" else "ms", subColor = color(DriftMeasure.HRV),
            onClick = { openMeasure(Measure.HRV) },
        ) { MiniLine(hrv.days, Palette.Hrv, it) }
        val (time, half) = bed.average?.let { clock(it).split(' ') }.orEmpty().let { it.getOrNull(0) to it.getOrNull(1) }
        WeekCard(
            tr("Bedtime", "ঘুমের সময়"), time ?: "—",
            bed.spread?.let { tr("varies ${hm(it)}", "তফাত ${decimal(it / 60.0)}ঘ") } ?: few,
            Modifier.weight(1f), unit = half.orEmpty(), onClick = { open(Tab.SLEEP) },
        ) { MiniDots(bed.days, Palette.Ink, it) }
    }
}

/** One plain line about the day, from the recovery band. */
@Composable
private fun headline(recovery: Recovery): String = when (recovery) {
    is Recovery.Ready -> when (recovery.band) {
        Band.GOOD -> tr("Ready for a strong day", "আজ শরীর ভালো অবস্থায়")
        Band.MODERATE -> tr("Take it steady today", "আজ স্বাভাবিক গতিতে চলুন")
        Band.LOW -> tr("Go easy today", "আজ শরীরকে আরাম দিন")
    }
    is Recovery.Calibrating -> tr("Still learning your body", "আপনার শরীর চিনছি")
    is Recovery.Missing -> tr("Waiting for last night", "গত রাতের ডেটার অপেক্ষা")
}

@Composable
fun recoveryWord(recovery: Recovery): Pair<String, Color> = when (recovery) {
    is Recovery.Ready -> when (recovery.band) {
        Band.GOOD -> tr("Good", "ভালো") to Palette.Good
        Band.MODERATE -> tr("Fair", "মাঝারি") to Palette.Warn
        Band.LOW -> tr("Low", "কম") to Palette.Bad
    }
    is Recovery.Calibrating -> tr("Learning you", "শিখছি") to Palette.Warn
    is Recovery.Missing -> tr("No score", "স্কোর নেই") to Palette.Muted
}

@Composable
fun vitalWord(vital: Vital): Pair<String, Color> {
    val good = Palette.Good
    val warn = Palette.Warn
    val plain = LocalContentColor.current
    val faint = MaterialTheme.colorScheme.onSurfaceVariant
    return when (vital.status) {
        VitalStatus.IN_RANGE -> tr("In your usual range", "আপনার স্বাভাবিক সীমায়") to good
        VitalStatus.ABOVE -> tr("Above your usual", "স্বাভাবিকের চেয়ে বেশি") to warn
        VitalStatus.BELOW -> tr("Below your usual", "স্বাভাবিকের চেয়ে কম") to warn
        VitalStatus.LEARNING -> tr(
            "Learning your range: ${vital.nights}/${HealthMonitor.MIN_NIGHTS} nights",
            "সীমা শিখছি: ${vital.nights}/${HealthMonitor.MIN_NIGHTS} রাত",
        ) to plain
        VitalStatus.MISSING -> tr("No reading last night", "গত রাতে রিডিং নেই") to faint
    }
}

@Composable
private fun RecoveryExplained(recovery: Recovery, state: HomeState, profile: Profile) {
    var open by rememberSaveable { mutableStateOf(false) }
    Panel {
        Heading(tr("About Recovery", "রিকভারি সম্পর্কে"))
        when (recovery) {
            is Recovery.Calibrating -> Muted(
                tr(
                    "A score appears after ${recovery.required} earlier nights with HRV and sleeping heart rate. You have ${recovery.nights}.",
                    "HRV আর ঘুমের হার্ট রেটসহ আগের ${recovery.required} রাত জমলে স্কোর আসবে। এখন আছে ${recovery.nights}।",
                ),
            )
            is Recovery.Missing -> {
                val names = recovery.inputs.map {
                    when (it) {
                        Input.HRV -> "HRV"
                        Input.SLEEP_HR -> tr("sleeping heart rate", "ঘুমের হার্ট রেট")
                        Input.SLEEP -> tr("sleep", "ঘুম")
                    }
                }.joinToString()
                Muted(tr("No data for last night: $names. Open Kstyle to sync the band.", "গত রাতের ডেটা নেই: $names। ব্যান্ড sync করতে Kstyle খুলুন।"))
            }
            is Recovery.Ready -> {
                Part("HRV ${recovery.hrvMs.roundToInt()} ms", tr("usual ${recovery.hrvBaseline.mean.roundToInt()} · 40%", "সাধারণত ${recovery.hrvBaseline.mean.roundToInt()} · ৪০%"), recovery.hrvPart)
                Part(
                    tr("Sleeping HR ${recovery.sleepHr.roundToInt()}", "ঘুমের হার্ট রেট ${recovery.sleepHr.roundToInt()}"),
                    tr("usual ${recovery.sleepHrBaseline.mean.roundToInt()} · 30%", "সাধারণত ${recovery.sleepHrBaseline.mean.roundToInt()} · ৩০%"),
                    recovery.sleepHrPart,
                )
                Part(tr("Sleep ${hm(recovery.asleepMin)}", "ঘুম ${hm(recovery.asleepMin)}"), tr("need ${hm(recovery.needMin)} · 30%", "দরকার ${hm(recovery.needMin)} · ৩০%"), recovery.sleepPart)
                RecoveryReasons(state, profile, recovery)
                TextButton(onClick = { open = !open }) { Text(tr("Formula", "সূত্র")) }
                if (open) {
                    Muted(
                        tr(
                            "HRV and heart rate are the middle reading of the night, so a few odd readings do not change the score. Compared with your own last 28 days, without nights under 3 hours. An estimate, not a medical measure.",
                            "HRV আর হার্ট রেট রাতের মাঝামাঝি রিডিং, তাই দু-একটা অস্বাভাবিক রিডিংয়ে স্কোর তেমন বদলায় না। নিজের গত ২৮ দিনের সাথে তুলনা, ৩ ঘণ্টার কম ঘুমের রাত বাদে। আনুমানিক, চিকিৎসার মাপ নয়।",
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun Part(label: String, context: String, part: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth()) {
            // Both sides sit on one line of text, though their sizes differ.
            Text(label, Modifier.weight(1f).alignByBaseline(), fontSize = 14.sp)
            Muted(context, Modifier.alignByBaseline())
        }
        Bar(part / 100f)
    }
}
