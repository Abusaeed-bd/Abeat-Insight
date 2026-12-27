package com.abusaeed.rytmo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abusaeed.rytmo.data.Accent
import com.abusaeed.rytmo.data.Settings
import com.abusaeed.rytmo.data.ThemeChoice
import com.abusaeed.rytmo.domain.CoachTopic
import com.abusaeed.rytmo.domain.DistanceUnit
import com.abusaeed.rytmo.domain.EnergyUnit
import com.abusaeed.rytmo.domain.HeightUnit
import com.abusaeed.rytmo.domain.WeightUnit
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId

/** The parts of Settings. [MENU] is the short list that opens the others. */
enum class SettingsPart { MENU, DATA, LOOK, UNITS, AUTOMATIC, QUESTIONS, WEATHER, BACKUP, PRIVACY }

@Composable
private fun partName(part: SettingsPart) = when (part) {
    SettingsPart.MENU -> tr("Settings", "সেটিংস")
    SettingsPart.DATA -> tr("Band and health data", "ব্যান্ড ও স্বাস্থ্য ডেটা")
    SettingsPart.LOOK -> tr("Look and language", "সাজ ও ভাষা")
    SettingsPart.UNITS -> tr("Units", "একক")
    SettingsPart.AUTOMATIC -> tr("Reminders and automatic", "মনে করানো ও নিজে থেকে")
    SettingsPart.QUESTIONS -> tr("Coach questions", "কোচের প্রশ্ন")
    SettingsPart.WEATHER -> tr("Weather", "আবহাওয়া")
    SettingsPart.BACKUP -> tr("Backup", "Backup")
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
    TextButton(onClick = back) { Text(if (inMenu) tr("‹ Back", "‹ ফিরে যান") else tr("‹ Settings", "‹ সেটিংস")) }
    Title(partName(part))

    when (part) {
        SettingsPart.MENU -> Menu(profile, privacy, viewModel, onProfile, onPart)
        SettingsPart.DATA -> HealthData(onBand, onHealthConnect, onDataCheck)
        SettingsPart.LOOK -> LookChoices(viewModel, onToggleLanguage, onAppearanceChanged)
        SettingsPart.UNITS -> UnitChoices(viewModel)
        SettingsPart.AUTOMATIC -> AutomaticSection(onChooseBand = onBand)
        SettingsPart.QUESTIONS -> QuestionChoices(viewModel)
        SettingsPart.WEATHER -> WeatherChoices(viewModel)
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
        Modifier
            .fillMaxWidth()
            .card(tint = Palette.Brand)
            .clickable(onClick = onProfile)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(profile.name, 56, Modifier.clip(CircleShape).border(2.dp, Palette.Brand, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(
                profile.name.ifEmpty { tr("Your profile", "আপনার প্রোফাইল") },
                fontFamily = HeadingFont, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
            )
            Muted(tr("Profile and goals", "প্রোফাইল ও লক্ষ্য"))
        }
        Text("›", color = Palette.Muted, fontSize = 22.sp)
    }

    val bangla = LocalConfiguration.current.locales[0].language == "bn"
    val theme = when (prefs.theme) {
        ThemeChoice.DARK -> tr("Dark", "গাঢ়")
        ThemeChoice.LIGHT -> tr("Light", "উজ্জ্বল")
        ThemeChoice.SYSTEM -> tr("Auto", "অটো")
    }
    val colour = prefs.accent.label().let { tr(it.first, it.second) }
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

    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            partName(SettingsPart.DATA), sub = tr("BioKoop, Health Connect", "BioKoop, Health Connect"),
            onClick = { onPart(SettingsPart.DATA) }, icon = Glyph.BAND, tint = Palette.Brand,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.LOOK), sub = "$theme, $colour, ${if (bangla) "বাংলা" else "English"}",
            onClick = { onPart(SettingsPart.LOOK) }, icon = Glyph.PALETTE, tint = Palette.Hrv,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.UNITS), sub = units,
            onClick = { onPart(SettingsPart.UNITS) }, icon = Glyph.RULER, tint = Palette.Move,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.AUTOMATIC), sub = tr("$reminders reminders on, $background", "$reminders টা মনে করানো চালু, $background"),
            onClick = { onPart(SettingsPart.AUTOMATIC) }, icon = Glyph.SYNC, tint = Palette.Energy,
        )
        Divide()
        val asked by viewModel.questions.collectAsStateWithLifecycle()
        val topics = CoachTopic.entries.size - asked.off.size
        SettingRow(
            partName(SettingsPart.QUESTIONS),
            sub = tr("$topics of ${CoachTopic.entries.size} subjects on", "${CoachTopic.entries.size} টার মধ্যে $topics টা বিষয় চালু"),
            onClick = { onPart(SettingsPart.QUESTIONS) }, icon = Glyph.COACH, tint = Palette.Brand,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.WEATHER), sub = weatherSummary(weather),
            onClick = { onPart(SettingsPart.WEATHER) }, icon = Glyph.CLOUD, tint = Palette.Oxygen,
        )
    }

    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            partName(SettingsPart.BACKUP),
            sub = when {
                !privacy.cloudBackup -> tr("Google backup off", "Google backup বন্ধ")
                privacy.lastBackup == 0L -> tr("Google account, none taken yet", "Google account, এখনো হয়নি")
                else -> Instant.ofEpochMilli(privacy.lastBackup).atZone(ZoneId.systemDefault()).toLocalDate()
                    .let { tr("Google account, last $it", "Google account, শেষ $it") }
            },
            onClick = { onPart(SettingsPart.BACKUP) }, icon = Glyph.SAVE, tint = Palette.Oxygen,
        )
        Divide()
        SettingRow(
            partName(SettingsPart.PRIVACY), sub = tr("App lock, screenshots, delete", "অ্যাপ লক, screenshot, মোছা"),
            onClick = { onPart(SettingsPart.PRIVACY) }, icon = Glyph.LOCK, tint = Palette.Sleep,
        )
    }

    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    Muted("Abeat Insight $version", Modifier.fillMaxWidth().wrapContentWidth())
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
private fun HealthData(onBand: () -> Unit, onHealthConnect: () -> Unit, onDataCheck: () -> Unit) {
    Column(Modifier.fillMaxWidth().card()) {
        SettingRow(
            tr("BioKoop band (direct)", "BioKoop ব্যান্ড (সরাসরি)"),
            sub = tr("Experimental: read from the band itself", "পরীক্ষামূলক: ব্যান্ড থেকেই পড়া"),
            onClick = onBand, icon = Glyph.BAND, tint = Palette.Brand,
        )
        Divide()
        SettingRow(
            tr("Health Connect access", "Health Connect অনুমতি"),
            onClick = onHealthConnect, icon = Glyph.SHIELD, tint = Palette.Oxygen,
        )
        Divide()
        SettingRow(
            tr("Data check", "ডেটা যাচাই"), sub = tr("See what arrives from each app", "কোন অ্যাপ থেকে কী আসছে"),
            onClick = onDataCheck, icon = Glyph.SEARCH, tint = Palette.Hrv,
        )
    }
}

@Composable
private fun LookChoices(viewModel: HomeViewModel, onToggleLanguage: () -> Unit, onAppearanceChanged: () -> Unit) {
    val prefs = LocalPrefs.current
    Column(Modifier.fillMaxWidth().card()) {
        SegmentRow(
            tr("Theme", "থিম"), Glyph.CONTRAST, Palette.Sleep,
            listOf(
                ThemeChoice.DARK to tr("Dark", "গাঢ়"),
                ThemeChoice.LIGHT to tr("Light", "উজ্জ্বল"),
                ThemeChoice.SYSTEM to tr("Auto", "অটো"),
            ),
            prefs.theme,
        ) {
            viewModel.savePrefs(prefs.copy(theme = it))
            onAppearanceChanged()
        }
        Divide()
        SegmentRow(
            tr("Text size", "লেখার আকার"), Glyph.RULER, Palette.Energy,
            listOf(false to tr("Normal", "সাধারণ"), true to tr("Large", "বড়")),
            prefs.largeText,
        ) {
            viewModel.savePrefs(prefs.copy(largeText = it))
            onAppearanceChanged()
        }
        Divide()
        ColourRow(prefs.accent) {
            viewModel.savePrefs(prefs.copy(accent = it))
            onAppearanceChanged()
        }
        Divide()
        val bangla = LocalConfiguration.current.locales[0].language == "bn"
        SegmentRow(tr("Language", "ভাষা"), Glyph.GLOBE, Palette.Oxygen, listOf(false to "English", true to "বাংলা"), bangla) { onToggleLanguage() }
        Divide()
        SegmentRow(
            tr("Week starts", "সপ্তাহ শুরু"), Glyph.CALENDAR, Palette.Energy,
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
            tr("Height", "উচ্চতা"), Glyph.RULER, Palette.Brand,
            listOf(HeightUnit.FEET to tr("ft·in", "ফুট"), HeightUnit.CM to tr("cm", "সেমি")),
            prefs.heightUnit,
        ) { viewModel.savePrefs(prefs.copy(heightUnit = it)) }
        Divide()
        SegmentRow(
            tr("Weight", "ওজন"), Glyph.WEIGHT, Palette.Hrv,
            listOf(WeightUnit.KG to tr("kg", "কেজি"), WeightUnit.LB to tr("lb", "পাউন্ড")),
            prefs.weightUnit,
        ) { viewModel.savePrefs(prefs.copy(weightUnit = it)) }
        Divide()
        SegmentRow(
            tr("Distance", "দূরত্ব"), Glyph.ROUTE, Palette.Move,
            listOf(DistanceUnit.KM to tr("km", "কিমি"), DistanceUnit.MILES to tr("miles", "মাইল")),
            prefs.distanceUnit,
        ) { viewModel.savePrefs(prefs.copy(distanceUnit = it)) }
        Divide()
        SegmentRow(
            tr("Energy", "শক্তি"), Glyph.CALORIES, Palette.MoveDeep,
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
        SettingRow(
            tr("Weather on Today", "Today-তে আবহাওয়া"), sub = weatherSummary(weather),
            onClick = { setup = true }, icon = Glyph.CLOUD, tint = Palette.Oxygen,
        )
        if (weather.on) {
            Divide()
            SettingRow(tr("Turn weather off", "আবহাওয়া বন্ধ করুন"), onClick = viewModel.weather::turnOff, icon = Glyph.EYEOFF, tint = Palette.Muted)
        }
    }
    if (setup) WeatherSetup(viewModel.weather) { setup = false }
}

/** One round swatch for each colour the app can wear; the chosen one has a ring. */
@Composable
private fun ColourRow(selected: Accent, choose: (Accent) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Badge(Glyph.PALETTE, Palette.Brand)
            Text(tr("Colour of buttons and icons", "বাটন ও আইকনের রং"), Modifier.weight(1f), fontSize = 15.sp)
            val name = selected.label()
            Text(tr(name.first, name.second), color = Palette.Muted, fontSize = 14.sp)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            Accent.entries.forEach { accent ->
                val tones = lookOf(accent).night
                val name = accent.label()
                val spoken = tr(name.first, name.second)
                val on = accent == selected
                Box(
                    Modifier
                        .size(44.dp)
                        .border(2.dp, if (on) Palette.Ink else Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(Color(tones.brand))
                        .selectable(selected = on, role = Role.RadioButton) { if (!on) choose(accent) }
                        .semantics { contentDescription = spoken },
                )
            }
        }
    }
}
