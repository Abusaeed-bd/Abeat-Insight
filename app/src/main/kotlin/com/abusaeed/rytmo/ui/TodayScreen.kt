package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.Load
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
) {
    val date = LocalDay.current
    val zone = ZoneId.systemDefault()
    val day = state.days.on(date)
    val today = state.today
    val recovery = RecoveryScore.compute(date, state.days, profile.sleepNeedMin)
    val sleepScore = day?.let { SleepAnalysis.score(it, profile.sleepNeedMin) }
    val heart = Sources.preferred(today?.readings?.get(DataType.HEART_RATE).orEmpty())
    val exercise = today?.readings?.get(DataType.EXERCISE).orEmpty()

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
    val (word, color) = recoveryWord(recovery)
    var why by rememberSaveable { mutableStateOf(false) }
    val asleep = day?.asleepMin

    LocalPrefs.current.fast?.let { fast -> Rise(1) { RamadanCard(fast, notes, viewModel) } }

    Rise(1) {
        HeroCard(
            headline = headline(recovery),
            advice = todaysAdvice(state, profile, notes, recovery),
            fraction = p * when (recovery) {
                is Recovery.Ready -> recovery.score / 100f
                is Recovery.Calibrating -> recovery.nights / recovery.required.toFloat()
                is Recovery.Missing -> 0f
            },
            centre = when (recovery) {
                is Recovery.Ready -> up(recovery.score).toString()
                is Recovery.Calibrating -> "${recovery.nights}/${recovery.required}"
                is Recovery.Missing -> "—"
            },
            word = word,
            wordColor = color,
            onReplay = { replay++ },
            onWhy = { why = !why },
        )
    }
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

    Rise(2) { DriftCard(state.days) }

    // One question at a time: how the person feels first, then the coach's.
    val context = LocalContext.current
    if (!felt) {
        Rise(2) { FeelCard(state, profile, notes, viewModel) }
    } else {
        Rise(2) {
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
    val latestOxygen = Sources.preferred(today?.readings?.get(DataType.SPO2).orEmpty()).maxByOrNull { it.time }
    val oxygen = latestOxygen?.value ?: day?.spo2
    val none = tr("No reading", "রিডিং নেই")

    CardRow {
        Rise(3, Modifier.weight(1f)) {
            SmallCard(
                tr("Sleep score", "ঘুমের স্কোর"), sleepScore?.let { up(it.score).toString() } ?: "—",
                asleep?.let { hm(it) } ?: none, Modifier.fillMaxWidth(), { open(Tab.SLEEP) },
            ) { NightBars((5L downTo 0L).map { state.days.on(date.minusDays(it))?.asleepMin }, p) }
        }
        Rise(4, Modifier.weight(1f)) {
            val load = day?.load
            SmallCard(
                tr("Load", "লোড"), load?.let { decimal(it * p) } ?: "—",
                when {
                    profile.age == 0 -> tr("Add birth date", "জন্ম তারিখ দিন")
                    target == null -> tr("of 21", "২১-এর মধ্যে")
                    else -> tr("goal ${decimal(target.low)}–${decimal(target.high)}", "লক্ষ্য ${decimal(target.low)}–${decimal(target.high)}")
                },
                Modifier.fillMaxWidth(), { open(Tab.ACTIVITY) },
            ) { HalfArc(load?.let { p * (it / 21.0).toFloat() } ?: 0f) }
        }
        Rise(5, Modifier.weight(1f)) {
            val steps = day?.steps
            val goal = profile.stepGoal
            SmallCard(
                tr("Steps", "পদক্ষেপ"), steps?.let { number((it * p).roundToLong()) } ?: "—",
                when {
                    steps == null -> none
                    steps >= goal -> tr("goal reached", "লক্ষ্য পূরণ")
                    else -> tr("${number(goal - steps)} to go", "আর ${number(goal - steps)}")
                },
                Modifier.fillMaxWidth(), { open(Tab.ACTIVITY) },
            ) { IconChip(Glyph.STEPS, Palette.Brand) }
        }
    }
    var aboutEnergy by rememberSaveable { mutableStateOf(false) }
    CardRow {
        Rise(6, Modifier.weight(1f)) {
            val bpm = latestHeart?.value?.roundToInt()
            SmallCard(
                tr("Heart rate", "হার্ট রেট"), bpm?.let { up(it).toString() } ?: "—",
                latestHeart?.let { clock(it.time) } ?: none, Modifier.fillMaxWidth(),
                {
                    BodyReading.picked = BodyReading.HEART
                    open(Tab.BODY)
                },
                unit = if (bpm == null) "" else "bpm",
            ) {
                if (bpm != null) PulseLine(Palette.Heart, Modifier.fillMaxWidth().height(24.dp), 1600)
                else IconChip(Glyph.HEART, Palette.Heart, moving = false)
            }
        }
        Rise(7, Modifier.weight(1f)) {
            val percent = oxygen?.roundToInt()
            SmallCard(
                tr("Oxygen", "অক্সিজেন"), percent?.let { up(it).toString() } ?: "—",
                latestOxygen?.let { clock(it.time) } ?: if (percent != null) tr("last night", "গত রাতে") else none,
                Modifier.fillMaxWidth(),
                {
                    BodyReading.picked = BodyReading.OXYGEN
                    open(Tab.BODY)
                },
                unit = if (percent == null) "" else "%",
            ) { GrowBar(percent?.let { it / 100f } ?: 0f, Palette.Oxygen) }
        }
        Rise(8, Modifier.weight(1f)) {
            val now = energy?.last()?.second
            SmallCard(
                tr("Energy", "এনার্জি"), now?.let { up(it).toString() } ?: "—",
                if (now == null) none else tr("estimate", "আনুমানিক"), Modifier.fillMaxWidth(), { aboutEnergy = !aboutEnergy },
            ) { GrowBar(now?.let { it / 100f } ?: 0f, Palette.Energy) }
        }
    }
    if (aboutEnergy) {
        Muted(
            energy?.let {
                tr(
                    "Energy is an estimate from your sleep, Recovery and heart rate. It started the day at ${it.first().second}.",
                    "এনার্জি আপনার ঘুম, রিকভারি আর হার্ট রেট থেকে আনুমানিক। দিন শুরু হয়েছে ${it.first().second} দিয়ে।",
                )
            } ?: tr("Energy needs last night’s sleep with the band.", "এনার্জির জন্য গত রাতে ব্যান্ড পরে ঘুমাতে হবে।"),
        )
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
    val paper = LocalPaper.current
    val good = if (paper) Paper.Good else Palette.Good
    val warn = if (paper) Paper.Warn else Palette.Warn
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

@Composable
private fun CardRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
}
