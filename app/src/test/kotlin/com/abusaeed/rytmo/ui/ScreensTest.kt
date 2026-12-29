package com.abusaeed.rytmo.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.abusaeed.rytmo.domain.DataType
import com.abusaeed.rytmo.domain.DayData
import com.abusaeed.rytmo.domain.DayRaw
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.Measure
import com.abusaeed.rytmo.domain.Recovery
import com.abusaeed.rytmo.domain.RecoveryScore
import com.abusaeed.rytmo.domain.Sample
import com.abusaeed.rytmo.domain.SleepAnalysis
import com.abusaeed.rytmo.domain.SleepSession
import com.abusaeed.rytmo.domain.Sources
import com.abusaeed.rytmo.domain.StageSpan
import com.abusaeed.rytmo.domain.StageType
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import kotlin.math.sin
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ErrorCollector
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer

/**
 * Opens every tab with made-up readings, in the looks and languages it can wear, and saves a picture
 * of each in build/screens. A page that cannot be drawn fails here and not on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w412dp-h1900dp-xhdpi")
class ScreensTest {
    private val source = Sources.KSTYLE
    private lateinit var zone: ZoneId
    private lateinit var today: LocalDate

    /** Looks at every page before failing, so that one run tells all there is to mend. */
    @get:Rule
    val problems = ErrorCollector()

    @Before
    fun clock() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka"))
        zone = ZoneId.systemDefault()
        today = LocalDate.now()
        // One frame each 25 ms of the test's own clock, and none while that clock stands still.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(25))
    }

    /** Ninety invented days that rise and fall a little, one of them with no night. */
    private fun days(raisedHeart: Double): List<DaySummary> = (90 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        val swing = sin(back * 1.3)
        val asleep = (410 + 45 * swing).toInt()
        val bed = date.atStartOfDay(zone).toInstant().plusSeconds((20 + 50 * sin(back * 0.9)).toLong() * 60)
        val night = back != 3
        DaySummary(
            date = date,
            asleepMin = asleep.takeIf { night }, inBedMin = (asleep + 8).takeIf { night }, awakeMin = 8.takeIf { night },
            deepMin = 78.takeIf { night }, remMin = 60.takeIf { night }, lightMin = (asleep - 138).takeIf { night },
            bedTime = bed.takeIf { night }, wakeTime = bed.plusSeconds((asleep + 8) * 60L).takeIf { night },
            hrvMs = (42 + 5 * swing).takeIf { night },
            sleepHr = (60 - 2 * swing + if (back < 7) raisedHeart else 0.0).takeIf { night },
            spo2 = 97.4.takeIf { night }, steps = if (back == 0) 4321 else (7200 + 1900 * sin(back * 0.7)).toLong(),
            activeKcal = 290.0, sleepSource = source, stepsSource = source,
            load = if (back == 0) 1.4 else 3.0 + 1.4 * sin(back * 2.1),
        )
    }

    private fun state(raisedHeart: Double = 5.0, empty: Boolean = false): HomeState {
        if (empty) return HomeState(phase = Phase.READY, today = DayData(today, emptyMap(), emptyList(), emptySet(), true))
        val days = days(raisedHeart)
        val day = days.last()
        val midnight = today.atStartOfDay(zone).toInstant()
        val now = Instant.now()
        fun every(minutes: Long, value: (Int) -> Double) = generateSequence(midnight) { it.plusSeconds(minutes * 60) }
            .takeWhile { it < now }.mapIndexed { i, at -> Sample(at, value(i), source) }.toList()
        val heart = every(5) { 68 + 14 * sin(it / 30.0) + if (it > 190) 26.0 else 0.0 }
        val hrv = every(20) { 42 + 9 * sin(it / 3.0) }
        val oxygen = every(20) { 97 + sin(it / 2.0) }
        var at = day.bedTime!!
        val stages = listOf(4 to "L", 12 to "D", 43 to "L", 7 to "R", 8 to "A", 26 to "L", 13 to "D", 60 to "L", 21 to "R", 70 to "L", 53 to "D", 60 to "L", 32 to "R").map { (minutes, kind) ->
            val type = when (kind) { "L" -> StageType.LIGHT; "D" -> StageType.DEEP; "R" -> StageType.REM; else -> StageType.AWAKE }
            StageSpan(at, at.plusSeconds(minutes * 60L), type).also { at = it.end }
        }
        val sleep = listOf(SleepSession(stages.first().start, stages.last().end, stages, source))
        return HomeState(
            phase = Phase.READY, days = days,
            today = DayData(
                today,
                mapOf(
                    DataType.HEART_RATE to heart, DataType.HRV to hrv, DataType.SPO2 to oxygen,
                    DataType.STEPS to every(60) { 240.0 }, DataType.DISTANCE to listOf(Sample(now, 3100.0, source)),
                    DataType.ACTIVE_KCAL to listOf(Sample(now, 212.0, source)),
                ),
                sleep, emptySet(), true,
            ),
            recent = DayRaw(heartRate = heart, hrv = hrv, spo2 = oxygen, sleep = sleep), syncedAt = now,
        )
    }

    private val person = Profile(
        name = "Sample", birthDate = LocalDate.of(1994, 5, 1), age = 32, heightCm = 168f, stepGoal = 8000,
        sleepNeedMin = 480, wakeAt = 420, trackCycle = false, googleName = "", googleEmail = "",
    )

    private val privacy = Privacy(cloudBackup = true, lastBackup = 0, askAboutBackup = false, appLock = false, hideScreen = false)

    private fun shoot(name: String, look: Look = Look.BLACK, shows: List<String> = emptyList(), moving: Boolean = false, page: @Composable (HomeViewModel) -> Unit) {
        val began = System.currentTimeMillis()
        val application = RuntimeEnvironment.getApplication()
        // With the phone's animations switched off everything goes straight to where it ends.
        android.provider.Settings.Global.putFloat(application.contentResolver, "animator_duration_scale", if (moving) 1f else 0f)
        val steps = if (moving) 60 else 12
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val viewModel = HomeViewModel(application)
        val prefs = Prefs(look = look)
        viewModel.savePrefs(prefs)
        var frames = 0
        activity.setContent {
            if (moving) LaunchedEffect(Unit) { while (true) withFrameNanos { frames++ } }
            RytmoTheme {
                CompositionLocalProvider(LocalPrefs provides prefs, LocalDay provides today, LocalContentColor provides Palette.Ink) {
                    Box(Modifier.fillMaxSize().background(Palette.page)) {
                        Column(
                            Modifier.fillMaxSize().padding(bottom = 72.dp).verticalScroll(rememberScrollState())
                                .padding(horizontal = PAGE_EDGE, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) { page(viewModel) }
                        Box(Modifier.align(Alignment.BottomCenter)) { FloatingBar(Tab.entries.firstOrNull { name.contains(it.name, true) } ?: Tab.TODAY) {} }
                    }
                }
            }
        }
        val ready = System.currentTimeMillis()
        repeat(steps) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)) }
        println("page $name: ready after ${ready - began} ms, settled after ${System.currentTimeMillis() - ready} ms, $frames frames counted")
        val view = activity.window.decorView
        assertTrue("$name has a size", view.width > 0 && view.height > 0)
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        File("build/screens").apply { mkdirs() }.resolve("$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val texts = texts(view)
        val written = texts.map { it.layoutInput.text.text }
        shows.filterNot { it in written }.forEach { problems.addError(AssertionError("$name does not show $it")) }
        val cut = texts.filter { text ->
            (0 until text.lineCount).any { text.isLineEllipsized(it) || text.getLineRight(it) - text.getLineLeft(it) > text.size.width + 1f }
        }.map { it.layoutInput.text.text }.distinct()
        controller.pause().stop().destroy()
        if (cut.isNotEmpty()) problems.addError(AssertionError("$name on ${view.width / 2}dp cuts: ${cut.joinToString(" | ")}"))
    }

    /** Every text on the page, as it was laid out. */
    private fun texts(view: View): List<TextLayoutResult> {
        val found = mutableListOf<TextLayoutResult>()
        fun look(at: View) {
            if (at is RootForTest) {
                at.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false).forEach { node ->
                    node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(found)
                }
            }
            if (at is ViewGroup) (0 until at.childCount).forEach { look(at.getChildAt(it)) }
        }
        look(view)
        return found
    }

    private fun everyPage(suffix: String) {
        val state = state()
        shoot("today$suffix") { Today(state, it) }
        shoot("sleep$suffix") { SleepScreen(state, person, it, {}) {} }
        shoot("body$suffix") { BodyScreen(state, person, Notes(), it) {} }
        shoot("activity$suffix") { ActivityScreen(state, person, it, {}, {}) {} }
        shoot("insights$suffix") { InsightsScreen(state, person, Notes(), it, InsightsPlace(InsightsView.MAIN, Measure.RECOVERY, 30), {}) {} }
        shoot("settings$suffix") { SettingsScreen(SettingsPart.LOOK, {}, person, privacy, it, {}, {}, {}, {}, {}, {}) {} }
    }

    /** The narrowest phones in common use. */
    private fun smallPhone() {
        RuntimeEnvironment.setQualifiers("+en-w360dp-h1900dp")
        everyPage("-small")
    }

    private fun smallPhoneInBangla() {
        RuntimeEnvironment.setQualifiers("+bn-w360dp-h1900dp")
        everyPage("-small-bangla")
    }

    @Composable
    private fun Today(state: HomeState, viewModel: HomeViewModel) {
        TodayHeader(person.name, viewModel.weather, true) {}
        TodayScreen(state, person, Notes(), privacy, viewModel, {}, {}, {}, {}) {}
    }

    /** The numbers have finished counting up, and they are the ones worked out. */
    private fun todayBlack() {
        val state = state()
        val recovery = RecoveryScore.compute(today, state.days, person.sleepNeedMin) as Recovery.Ready
        val sleep = SleepAnalysis.score(state.days.last(), person.sleepNeedMin)!!
        shoot("today-black", shows = listOf("${recovery.score}", "${sleep.score}", "4,321", "1.4")) { viewModel -> Today(state, viewModel) }
    }

    private fun todayNavy() = state().let { shoot("today-navy", Look.NAVY) { viewModel -> Today(it, viewModel) } }
    private fun todayGreen() = state().let { shoot("today-green", Look.GREEN) { viewModel -> Today(it, viewModel) } }
    private fun todayDusk() = state().let { shoot("today-dusk", Look.DUSK) { viewModel -> Today(it, viewModel) } }
    private fun todayMorning() = state(raisedHeart = 0.0).let { shoot("today-morning", Look.MORNING) { viewModel -> Today(it, viewModel) } }

    /** Someone who has just installed the app. */
    private fun todayWithNothing() = state(empty = true).let { shoot("today-nothing") { viewModel -> Today(it, viewModel) } }

    private fun todayInBangla() {
        RuntimeEnvironment.setQualifiers("+bn-w412dp-h1900dp")
        val state = state()
        shoot("today-bangla") { viewModel -> Today(state, viewModel) }
    }

    private fun sleep() {
        val state = state()
        shoot("sleep") { viewModel ->
            ScreenHeader(Tab.SLEEP, person.name) {}
            SleepScreen(state, person, viewModel, {}) {}
        }
    }

    private fun sleepMorning() {
        val state = state()
        shoot("sleep-morning", Look.MORNING) { viewModel ->
            ScreenHeader(Tab.SLEEP, person.name) {}
            SleepScreen(state, person, viewModel, {}) {}
        }
    }

    private fun body() {
        val state = state()
        shoot("body") { viewModel ->
            ScreenHeader(Tab.BODY, person.name) {}
            BodyScreen(state, person, Notes(), viewModel) {}
        }
    }

    private fun activity() {
        val state = state()
        shoot("activity") { viewModel ->
            ScreenHeader(Tab.ACTIVITY, person.name) {}
            ActivityScreen(state, person, viewModel, {}, {}) {}
        }
    }

    private fun everythingEmpty() {
        val state = state(empty = true)
        shoot("body-nothing") { BodyScreen(state, person, Notes(), it) {} }
        shoot("activity-nothing") { ActivityScreen(state, person, it, {}, {}) {} }
        shoot("sleep-nothing") { SleepScreen(state, person, it, {}) {} }
        shoot("insights-nothing") { InsightsScreen(state, person, Notes(), it, InsightsPlace(InsightsView.MAIN, Measure.RECOVERY, 30), {}) {} }
    }

    private fun insights() {
        val state = state()
        shoot("insights") { viewModel ->
            ScreenHeader(Tab.INSIGHTS, person.name) {}
            InsightsScreen(state, person, Notes(), viewModel, InsightsPlace(InsightsView.MAIN, Measure.RECOVERY, 30), {}) {}
        }
        shoot("insights-detail") { viewModel ->
            InsightsScreen(state, person, Notes(), viewModel, InsightsPlace(InsightsView.DETAIL, Measure.ASLEEP, 7), {}) {}
        }
    }

    private fun settings() {
        SettingsPart.entries.filter { it == SettingsPart.MENU || it == SettingsPart.LOOK || it == SettingsPart.UNITS }.forEach { part ->
            shoot("settings-${part.name.lowercase()}") { viewModel ->
                SettingsScreen(part, {}, person, privacy, viewModel, {}, {}, {}, {}, {}, {}) {}
            }
        }
    }

    /**
     * All in one test: Compose keeps to the frame clock of the first test that uses it, so in a
     * second one nothing would move and every number would stay at the 0 it counts up from.
     */
    @Test
    fun everyPageIsDrawn() {
        todayBlack()
        state().let { shoot("today-moving", moving = true) { viewModel -> Today(it, viewModel) } }
        todayNavy()
        todayGreen()
        todayDusk()
        todayMorning()
        todayWithNothing()
        sleep()
        sleepMorning()
        body()
        activity()
        everythingEmpty()
        insights()
        settings()
        smallPhone()
        smallPhoneInBangla()
        todayInBangla()
    }
}
