package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.ScreenDay
import com.abusaeed.rytmo.data.ScreenUse
import com.abusaeed.rytmo.domain.FastTimes
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abusaeed.rytmo.background.Notices
import com.abusaeed.rytmo.data.TripEntity
import com.abusaeed.rytmo.domain.Biokoop
import com.abusaeed.rytmo.domain.CoachData
import com.abusaeed.rytmo.domain.CoachQuestion
import com.abusaeed.rytmo.domain.CoachQuestions
import com.abusaeed.rytmo.domain.CoachTopic
import com.abusaeed.rytmo.domain.CoachWords
import com.abusaeed.rytmo.domain.ReplyAction
import com.abusaeed.rytmo.domain.Sample
import com.abusaeed.rytmo.domain.SleepPlan
import com.abusaeed.rytmo.domain.TripKind
import com.abusaeed.rytmo.domain.Words
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
private fun say(words: Words) = tr(words.en, words.bn)

@Composable
fun topicName(topic: CoachTopic): String = when (topic) {
    CoachTopic.SLEEP -> tr("Sleep", "ঘুম")
    CoachTopic.MOOD -> tr("Mood and tiredness", "মন ও ক্লান্তি")
    CoachTopic.BODY -> tr("Body signals", "শরীরের লক্ষণ")
    CoachTopic.STRESS -> tr("Stress", "চাপ")
    CoachTopic.ACTIVITY -> tr("Walking and exercise", "হাঁটাচলা ও ব্যায়াম")
    CoachTopic.HEAT_WATER -> tr("Heat and water", "গরম ও পানি")
    CoachTopic.WEIGHT -> tr("Weight", "ওজন")
    CoachTopic.BAND -> tr("Wearing the band", "ব্যান্ড পরা")
    CoachTopic.HABITS -> tr("Habits and follow-up", "অভ্যাস ও খোঁজ নেওয়া")
    CoachTopic.GOAL -> tr("What you want to improve", "কী ভালো করতে চান")
    CoachTopic.SCREEN -> tr("Screen time", "স্ক্রিন টাইম")
}

/** Walks, runs and bicycle rides of the last seven days; null while trips are not being recorded. */
private fun activeMinutes(trips: List<TripEntity>, now: Instant): Int? {
    val own = setOf(TripKind.WALK.name, TripKind.RUN.name, TripKind.CYCLE.name)
    fun since(days: Long) = trips.filter { it.kind in own && it.startTime >= now.minusSeconds(days * 86_400).toEpochMilli() }
    return if (since(28).isEmpty()) null else (since(7).sumOf { it.movingSec } / 60).toInt()
}

private fun coachData(
    state: HomeState,
    profile: Profile,
    notes: Notes,
    stress: List<Sample>,
    trips: List<TripEntity>,
    feelsLike: Double?,
    today: LocalDate,
    minute: Int,
    now: Instant,
    zone: ZoneId,
    fast: FastTimes?,
    screen: List<ScreenDay>,
): CoachData {
    fun logged(type: String) = notes.logs.filter { it.type == type }.sortedBy { it.time }
        .map { Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate() to it.value }
    val water = logged("water")
    return CoachData(
        today = today,
        minute = minute,
        zone = zone,
        days = state.days,
        needMin = profile.sleepNeedMin,
        stepGoal = profile.stepGoal,
        feelings = notes.feelings(),
        weights = logged("weight"),
        waterToday = water.filter { it.first == today }.sumOf { it.second }.roundToInt(),
        // In Ramadan the day's water is not a calendar day's, and Today's card looks after it.
        logsWater = fast == null && water.any { it.first >= today.minusDays(7) },
        fasting = fast?.fasting(minute) == true,
        screen = screen,
        stress = stress,
        heart = state.recent.heartRate.filter { it.source == Biokoop.SOURCE },
        bandSteps = state.recent.bandSteps,
        napMinYesterday = SleepPlan.napMinutes(today.minusDays(1), state.recent.sleep, zone),
        activeMinutes = activeMinutes(trips, now),
        feelsLike = feelsLike,
    )
}

/**
 * One question of the coach, picked from the person's own numbers, with its answers. After an answer
 * the reply stays until the page is left.
 */
@Composable
fun QuestionCard(
    state: HomeState,
    profile: Profile,
    notes: Notes,
    viewModel: HomeViewModel,
    follow: (ReplyAction) -> Unit,
) {
    val memory by viewModel.questions.collectAsStateWithLifecycle()
    val trips by viewModel.trips.collectAsStateWithLifecycle()
    val weather by viewModel.weather.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val now = Instant.now()
    // "date|question|answer" of the one just answered.
    var done by rememberSaveable { mutableStateOf("") }
    var refused by rememberSaveable { mutableStateOf(false) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refused = !it }

    val stress by produceState<List<Sample>?>(null, state.syncedAt, state.recent) {
        value = viewModel.stressSince(today.minusDays(2))
    }
    val screen by produceState<List<ScreenDay>?>(null, today) { value = ScreenUse.days(context) }
    val parts = done.split('|').takeIf { it.size == 3 && it[0] == today.toString() }
    val answered = parts?.let { p -> CoachQuestion.entries.firstOrNull { it.name == p[1] } }

    val minute = LocalTime.now().let { it.hour * 60 + it.minute }
    val fast = LocalPrefs.current.fast
    // Not before the day's readings are in, or a missing night would be asked about too early.
    val picked = remember(state, profile, notes, memory, stress, trips, weather, today, minute, fast, screen) {
        val samples = stress
        val used = screen
        if (samples == null || used == null || state.syncing) {
            null
        } else {
            val data = coachData(state, profile, notes, samples, trips, weather.now?.forecast?.feels, today, minute, now, zone, fast, used)
            CoachQuestions.next(data, memory, now)
        }
    }
    val question = answered ?: picked ?: return
    if (answered == null) LaunchedEffect(question) { viewModel.questionShown(question) }

    val words = CoachWords.of(question)
    AskingCard {
        CardHead(tr("Coach asks", "কোচ জানতে চায়"), Glyph.COACH, MaterialTheme.colorScheme.primary)
        if (question == CoachQuestion.DID_YOU) {
            memory.triedYesterday(today)?.let { (asked, answer) ->
                CoachWords.of(asked).answers.getOrNull(answer)?.let {
                    Muted(tr("Yesterday: ", "কালকের পরামর্শ: ") + say(it.reply))
                }
            }
        }
        Text(say(words.question), fontSize = 17.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold)
        val choice = parts?.get(2)?.toIntOrNull()
        if (answered == null || choice == null) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                words.answers.forEachIndexed { index, answer ->
                    OutlinedButton(
                        onClick = {
                            done = "$today|${question.name}|$index"
                            viewModel.answerQuestion(question, index)
                            val action = question.actions[index]
                            val bed = action == ReplyAction.BED_AT_23 || action == ReplyAction.BED_AT_24
                            if (bed && !Notices.allowed(context) && Build.VERSION.SDK_INT >= 33) {
                                notify.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(say(answer.label), fontSize = 15.sp) }
                }
                if (!question.safety) {
                    TextButton(onClick = { viewModel.switchQuestions(question.topic, false) }) {
                        Text(
                            tr("Stop asking about this", "এই বিষয়ে আর জিজ্ঞেস করবেন না"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
                        )
                    }
                }
            }
        } else {
            Muted(say(words.answers[choice].label))
            Text(say(words.answers[choice].reply), fontSize = 16.sp, lineHeight = 24.sp)
            if (refused) {
                Muted(tr("Without the notification permission I cannot remind you.", "Notification অনুমতি না দিলে মনে করাতে পারব না।"))
            }
            val action = question.actions[choice]
            val next = when (action) {
                ReplyAction.REPORT -> tr("Make the report", "রিপোর্ট বানান")
                ReplyAction.BREATHE -> tr("Open Activity", "Activity খুলুন")
                ReplyAction.WEIGH -> tr("Open Body", "Body খুলুন")
                ReplyAction.BAND -> tr("Open the band page", "ব্যান্ডের পাতা খুলুন")
                else -> null
            }
            if (next != null) Button(onClick = { follow(action) }, Modifier.heightIn(min = 48.dp)) { Text(next) }
        }
    }
}
