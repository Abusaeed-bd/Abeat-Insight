package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.RecoveryScore
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import com.abusaeed.rytmo.data.CrashLog
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abusaeed.rytmo.data.Settings
import com.abusaeed.rytmo.domain.CoachTopic
import com.abusaeed.rytmo.domain.DistanceUnit
import com.abusaeed.rytmo.domain.EnergyUnit
import com.abusaeed.rytmo.domain.HeightUnit
import com.abusaeed.rytmo.domain.WeightUnit
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

/** The parts of Settings. [MENU] is the short list that opens the others. */
enum class SettingsPart { MENU, DATA, LOOK, UNITS, AUTOMATIC, QUESTIONS, WEATHER, BACKUP, PRIVACY, RAMADAN, SENSOR, UPDATE }

@Composable
private fun partName(part: SettingsPart) = when (part) {
    SettingsPart.MENU -> tr("Settings", "সেটিংস")
    SettingsPart.DATA -> tr("Band and health data", "ব্যান্ড ও স্বাস্থ্য ডেটা")
    SettingsPart.LOOK -> tr("Look and language", "সাজ ও ভাষা")
    SettingsPart.UNITS -> tr("Units", "একক")
    SettingsPart.AUTOMATIC -> tr("Reminders and automatic", "মনে করানো ও নিজে থেকে")
    SettingsPart.QUESTIONS -> tr("Coach questions", "কোচের প্রশ্ন")
    SettingsPart.WEATHER -> tr("Weather", "আবহাওয়া")
    SettingsPart.RAMADAN -> tr("Ramadan mode", "রমজান মোড")
    SettingsPart.SENSOR -> tr("Other heart rate sensor", "অন্য হার্ট রেট সেন্সর")
    SettingsPart.BACKUP -> tr("Backup", "Backup")
    SettingsPart.UPDATE -> tr("App update", "অ্যাপ আপডেট")
    SettingsPart.PRIVACY -> tr("Privacy and data", "গোপনীয়তা ও ডেটা")
}

@Composable
fun SettingsScreen(
    part: SettingsPart,
    onPart: (SettingsPart) -> Unit,
    profile: Profile,
    privacy: Privacy,
    viewModel: HomeViewModel,
    onProfile: () -> Unit,
    onDataCheck: () -> Unit,
    onBand: () -> Unit,
    onHealthConnect: () -> Unit,
    onToggleLanguage: () -> Unit,
    onAppearanceChanged: () -> Unit,
    onBack: () -> Unit,
) {
    val inMenu = part == SettingsPart.MENU
    val back = { if (inMenu) onBack() else onPart(SettingsPart.MENU) }
    BackHandler(onBack = back)
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val backName = if (inMenu) tr("Back", "ফিরে যান") else tr("Back to Settings", "সেটিংসে ফিরুন")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(width = 40.dp, height = 48.dp).clip(CardShape).clickable(role = Role.Button, onClick = back)
                .semantics { contentDescription = backName },
            contentAlignment = Alignment.CenterStart,
        ) { Chevron(Way.LEFT, 24.dp, Palette.Ink) }
        Title(partName(part), if (inMenu) "Abeat Insight $version" else null)
    }

    when (part) {
        SettingsPart.MENU -> Menu(profile, privacy, viewModel, onProfile, onPart)
        SettingsPart.DATA -> HealthData(onBand, onHealthConnect, onDataCheck) { onPart(SettingsPart.SENSOR) }
        SettingsPart.LOOK -> LookChoices(viewModel, onToggleLanguage, onAppearanceChanged)
        SettingsPart.UNITS -> UnitChoices(viewModel)
        SettingsPart.AUTOMATIC -> AutomaticSection(onChooseBand = onBand)
        SettingsPart.QUESTIONS -> QuestionChoices(viewModel)
        SettingsPart.WEATHER -> WeatherChoices(viewModel)
        SettingsPart.RAMADAN -> RamadanChoices(viewModel)
        SettingsPart.SENSOR -> SensorScreen()
        SettingsPart.UPDATE -> UpdateSection(viewModel.updates)
        SettingsPart.BACKUP -> BackupSection(privacy, viewModel)
        SettingsPart.PRIVACY -> PrivacySection(privacy, viewModel)
    }
}

@Composable
private fun Menu(
    profile: Profile,
    privacy: Privacy,
    viewModel: HomeViewModel,
    onProfile: () -> Unit,
    onPart: (SettingsPart) -> Unit,
) {
    val prefs = LocalPrefs.current
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clip(CardShape).clickable(role = Role.Button, onClick = onProfile).padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(profile.name, 64, Modifier.clip(CircleShape).border(2.dp, Palette.Brand, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(
                profile.name.ifEmpty { tr("Your profile", "আপনার প্রোফাইল") },
                fontFamily = HeadingFont, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium,
            )
            Muted(tr("Profile and goals", "প্রোফাইল ও লক্ষ্য"))
        }
        Chevron(Way.RIGHT)
    }

    val bangla = LocalConfiguration.current.locales[0].language == "bn"
    val units = listOf(
        if (prefs.heightUnit == HeightUnit.FEET) tr("ft·in", "ফুট") else tr("cm", "সেমি"),
        if (prefs.weightUnit == WeightUnit.KG) tr("kg", "কেজি") else tr("lb", "পাউন্ড"),
        if (prefs.distanceUnit == DistanceUnit.KM) tr("km", "কিমি") else tr("miles", "মাইল"),
        if (prefs.energyUnit == EnergyUnit.KCAL) "kcal" else "kJ",
    ).joinToString(", ")
    val settings = remember { Settings(context) }
    val reminders = listOf(settings.morningNotice, settings.bedNotice, settings.weighNotice).count { it }
    val background = if (settings.bandBackground) tr("band read on", "ব্যান্ড পড়া চালু") else tr("band read off", "ব্যান্ড পড়া বন্ধ")
    val weather by viewModel.weather.state.collectAsStateWithLifecycle()

    val asked by viewModel.questions.collectAsStateWithLifecycle()
    val topics = CoachTopic.entries.size - asked.off.size
    val update by viewModel.updates.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            partName(SettingsPart.DATA), sub = tr("BioKoop, Health Connect", "BioKoop, Health Connect"),
            onClick = { onPart(SettingsPart.DATA) }, icon = Glyph.BAND,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.BACKUP),
            sub = when {
                !privacy.cloudBackup -> tr("Google backup off", "Google backup বন্ধ")
                privacy.lastBackup == 0L -> tr("Google account, none taken yet", "Google account, এখনো হয়নি")
                else -> Instant.ofEpochMilli(privacy.lastBackup).atZone(ZoneId.systemDefault()).toLocalDate()
                    .let { java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH).format(it) }
                    .let { tr("Google account, last $it", "Google account, শেষ $it") }
            },
            onClick = { onPart(SettingsPart.BACKUP) }, icon = Glyph.SAVE,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.PRIVACY), sub = tr("App lock, screenshots, delete", "অ্যাপ লক, screenshot, মোছা"),
            onClick = { onPart(SettingsPart.PRIVACY) }, icon = Glyph.LOCK,
        )
    }

    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            partName(SettingsPart.LOOK), sub = "${tr(prefs.look.en, prefs.look.bn)}, ${if (prefs.largeText) tr("Large text", "বড় লেখা") else tr("Normal text", "সাধারণ লেখা")}, ${if (bangla) "বাংলা" else "English"}",
            onClick = { onPart(SettingsPart.LOOK) }, icon = Glyph.PALETTE,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.UNITS), sub = units,
            onClick = { onPart(SettingsPart.UNITS) }, icon = Glyph.RULER,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.WEATHER), sub = weatherSummary(weather),
            onClick = { onPart(SettingsPart.WEATHER) }, icon = Glyph.CLOUD,
        )
    }

    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            partName(SettingsPart.AUTOMATIC), sub = tr("$reminders reminders on, $background", "$reminders টা মনে করানো চালু, $background"),
            onClick = { onPart(SettingsPart.AUTOMATIC) }, icon = Glyph.SYNC,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.QUESTIONS),
            sub = tr("$topics of ${CoachTopic.entries.size} subjects on", "${CoachTopic.entries.size} টার মধ্যে $topics টা বিষয় চালু"),
            onClick = { onPart(SettingsPart.QUESTIONS) }, icon = Glyph.COACH,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.RAMADAN),
            sub = prefs.fast?.let {
                tr("On, sehri ${clock(it.sehriEnds)}, iftar ${clock(it.iftar)}", "চালু, সেহরি ${clock(it.sehriEnds)}, ইফতার ${clock(it.iftar)}")
            } ?: tr("Off", "বন্ধ"),
            onClick = { onPart(SettingsPart.RAMADAN) }, icon = Glyph.SLEEP,
        )
    }

    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            partName(SettingsPart.UPDATE), sub = updateSummary(update),
            onClick = { onPart(SettingsPart.UPDATE) }, icon = Glyph.SYNC,
        )
    }
}

/** Which subjects the coach may ask about, and the bedtime picked in one of its questions. */
@Composable
private fun QuestionChoices(viewModel: HomeViewModel) {
    val memory by viewModel.questions.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var bedGoal by remember { mutableIntStateOf(settings.bedGoal) }
    Muted(
        tr(
            "At most two questions a day, on Today. They are picked on this phone from your own readings. A safety message can come even after two.",
            "দিনে সর্বোচ্চ ২টা প্রশ্ন, Today পাতায়। আপনার ডেটা দেখে ফোনেই বাছা হয়। নিরাপত্তার বার্তা ২টার পরেও আসতে পারে।",
        ),
    )
    Column(Modifier.fillMaxWidth().card()) {
        CoachTopic.entries.forEachIndexed { index, topic ->
            if (index > 0) Divide()
            SwitchRow(topicName(topic), topic !in memory.off, { viewModel.switchQuestions(topic, it) })
        }
    }
    if (bedGoal >= 0) {
        Column(Modifier.fillMaxWidth().card()) {
            SettingRow(
                tr("Your picked bedtime: ", "আপনার ঠিক করা ঘুমের সময়: ") +
                    if (bedGoal == 0) tr("midnight", "রাত ১২টা") else tr("11 pm", "রাত ১১টা"),
                sub = tr("Tap to use the worked out time instead", "হিসাব করা সময়ে ফিরতে চাপুন"),
                onClick = {
                    settings.bedGoal = -1
                    bedGoal = -1
                },
            )
        }
    }
}

@Composable
private fun weatherSummary(weather: WeatherState): String =
    if (weather.problem != null) problemText(weather.problem) else when (weather.mode) {
        "here" -> tr("On, from your rough location", "চালু, আনুমানিক অবস্থান থেকে")
        "city" -> tr("On, for ${weather.city}", "চালু, ${weather.city}")
        else -> tr("Off. Nothing is sent over the internet", "বন্ধ। internet-এ কিছু যায় না")
    }

@Composable
private fun HealthData(onBand: () -> Unit, onHealthConnect: () -> Unit, onDataCheck: () -> Unit, onSensor: () -> Unit) {
    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            tr("BioKoop band (direct)", "BioKoop ব্যান্ড (সরাসরি)"),
            sub = tr("Experimental: read from the band itself", "পরীক্ষামূলক: ব্যান্ড থেকেই পড়া"),
            onClick = onBand, icon = Glyph.BAND,
        )
        Divide()
        SettingRow(
            tr("Health Connect access", "Health Connect অনুমতি"),
            onClick = onHealthConnect, icon = Glyph.SHIELD,
        )
        Divide()
        SettingRow(
            tr("Data check", "ডেটা যাচাই"), sub = tr("See what arrives from each app", "কোন অ্যাপ থেকে কী আসছে"),
            onClick = onDataCheck, icon = Glyph.SEARCH,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.SENSOR), sub = tr("Live readings from a chest strap or another band", "চেস্ট স্ট্র্যাপ বা অন্য ব্যান্ডের লাইভ রিডিং"),
            onClick = onSensor, icon = Glyph.HEART,
        )
        Divide()
        CrashRow()
    }
}

/** The five looks, tried on the person's own Recovery, then the choices about words. */
@Composable
private fun LookChoices(viewModel: HomeViewModel, onToggleLanguage: () -> Unit, onAppearanceChanged: () -> Unit) {
    val prefs = LocalPrefs.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val date = shownDay(state.days)
    val recovery = remember(state.days, date, profile.sleepNeedMin) { RecoveryScore.compute(date, state.days, profile.sleepNeedMin) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { RecoveryDial(recovery, 1f) }
    RecoveryWave(recovery, date, state.days, profile.sleepNeedMin, 1f, Modifier.bleed())

    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).selectableGroup()) {
        Look.entries.forEach { look ->
            val on = look == prefs.look
            Column(
                Modifier.weight(1f).clip(CardShape).selectable(selected = on, role = Role.RadioButton) { viewModel.savePrefs(prefs.copy(look = look)) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(look.face.top, look.face.glow)))
                        .border(if (on) 3.dp else 1.dp, if (on) Palette.Brand else Palette.Muted.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(16.dp).clip(CircleShape).background(look.face.brand)) }
                Text(
                    tr(look.en, look.bn), fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
    if (prefs.look != Look.MORNING) {
        Column(Modifier.fillMaxWidth().card()) {
            SwitchRow(
                tr("Morning colour by day", "দিনে ভোরের রং"), prefs.lookByDay,
                { viewModel.savePrefs(prefs.copy(lookByDay = it)) },
                sub = tr("From 6 am to 6 pm. Your pick comes back at night.", "সকাল ৬টা থেকে সন্ধ্যা ৬টা। রাতে আপনার বাছাই ফিরে আসবে।"),
            )
        }
    }
    Column(Modifier.fillMaxWidth().card()) {
        SegmentRow(
            tr("Text size", "লেখার আকার"), Glyph.RULER,
            listOf(false to tr("Normal", "সাধারণ"), true to tr("Large", "বড়")),
            prefs.largeText,
        ) {
            viewModel.savePrefs(prefs.copy(largeText = it))
            onAppearanceChanged()
        }
        Divide()
        val bangla = LocalConfiguration.current.locales[0].language == "bn"
        SegmentRow(tr("Language", "ভাষা"), Glyph.GLOBE, listOf(false to "English", true to "বাংলা"), bangla) { onToggleLanguage() }
        Divide()
        SegmentRow(
            tr("Week starts", "সপ্তাহ শুরু"), Glyph.CALENDAR,
            listOf(
                DayOfWeek.SATURDAY to tr("Sat", "শনি"),
                DayOfWeek.SUNDAY to tr("Sun", "রবি"),
                DayOfWeek.MONDAY to tr("Mon", "সোম"),
            ),
            prefs.weekStart,
        ) { viewModel.savePrefs(prefs.copy(weekStart = it)) }
    }
}

@Composable
private fun UnitChoices(viewModel: HomeViewModel) {
    val prefs = LocalPrefs.current
    Column(Modifier.fillMaxWidth().card()) {
        SegmentRow(
            tr("Height", "উচ্চতা"), Glyph.RULER,
            listOf(HeightUnit.FEET to tr("ft·in", "ফুট"), HeightUnit.CM to tr("cm", "সেমি")),
            prefs.heightUnit,
        ) { viewModel.savePrefs(prefs.copy(heightUnit = it)) }
        Divide()
        SegmentRow(
            tr("Weight", "ওজন"), Glyph.WEIGHT,
            listOf(WeightUnit.KG to tr("kg", "কেজি"), WeightUnit.LB to tr("lb", "পাউন্ড")),
            prefs.weightUnit,
        ) { viewModel.savePrefs(prefs.copy(weightUnit = it)) }
        Divide()
        SegmentRow(
            tr("Distance", "দূরত্ব"), Glyph.ROUTE,
            listOf(DistanceUnit.KM to tr("km", "কিমি"), DistanceUnit.MILES to tr("miles", "মাইল")),
            prefs.distanceUnit,
        ) { viewModel.savePrefs(prefs.copy(distanceUnit = it)) }
        Divide()
        SegmentRow(
            tr("Energy", "শক্তি"), Glyph.CALORIES,
            listOf(EnergyUnit.KCAL to "kcal", EnergyUnit.KJ to "kJ"),
            prefs.energyUnit,
        ) { viewModel.savePrefs(prefs.copy(energyUnit = it)) }
    }
}

@Composable
private fun WeatherChoices(viewModel: HomeViewModel) {
    val weather by viewModel.weather.state.collectAsStateWithLifecycle()
    var setup by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().card()) {
        SwitchRow(
            tr("Weather on Today", "Today-তে আবহাওয়া"), weather.on,
            { on -> if (on) setup = true else viewModel.weather.turnOff() },
            sub = weatherSummary(weather), icon = Glyph.CLOUD,
        )
        if (weather.on) {
            Divide()
            SettingRow(tr("Change the place", "জায়গা বদলান"), onClick = { setup = true })
        }
    }
    if (setup) WeatherSetup(viewModel.weather) { setup = false }
}

/** Shares where the app last stopped, if it ever did. */
@Composable
private fun CrashRow() {
    val context = LocalContext.current
    val report = remember { CrashLog.read(context) }
    SettingRow(
        tr("Crash report", "অ্যাপ বন্ধ হওয়ার রিপোর্ট"),
        sub = if (report == null) {
            tr("None recorded", "কিছু জমা নেই")
        } else {
            tr("Tap to send. Code places only, no health data.", "পাঠাতে চাপুন। শুধু কোডের জায়গা, কোনো স্বাস্থ্য ডেটা নেই।")
        },
        onClick = report?.let {
            {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, it)
                runCatching { context.startActivity(Intent.createChooser(send, null)) }
                Unit
            }
        },
        icon = Glyph.REPORT,
    )
}
