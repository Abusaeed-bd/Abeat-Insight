package com.abusaeed.rytmo.domain

import java.time.Instant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/** What a question is about. A person can switch off any of these. */
enum class CoachTopic { SLEEP, MOOD, BODY, STRESS, ACTIVITY, HEAT_WATER, WEIGHT, BAND, HABITS, GOAL, SCREEN }

/** What tapping an answer does, beyond showing the reply. */
enum class ReplyAction {
    NONE,

    /** A suggestion was taken up, so the next day asks whether it was done. */
    TRIED,

    /** Never ask this question again. */
    STOP,

    /** Show the same question again in half an hour. */
    LATER,
    REPORT,
    BREATHE,
    WEIGH,
    BAND,
    BED_AT_23,
    BED_AT_24,
    FOCUS_SLEEP,
    FOCUS_STRESS,
    FOCUS_FITNESS,
}

/** Hours of the day in which a question makes sense. */
data class AskTime(val from: Int, val until: Int) {
    companion object {
        val MORNING = AskTime(5, 12)
        val DAY = AskTime(9, 18)
        val EVENING = AskTime(17, 23)
        val NIGHT = AskTime(20, 24)
        val ANY = AskTime(0, 24)
    }
}

/** Everything the questions are decided from. Nothing missing is filled in. */
data class CoachData(
    val today: LocalDate,
    val minute: Int,
    val zone: ZoneId,
    val days: List<DaySummary> = emptyList(),
    val needMin: Int = 480,
    val stepGoal: Int = 8000,
    /** 1 (very tired) to 5 (great). */
    val feelings: Map<LocalDate, Int> = emptyMap(),
    /** Kilograms as entered, oldest first. */
    val weights: List<Pair<LocalDate, Double>> = emptyList(),
    val waterToday: Int = 0,
    val logsWater: Boolean = false,
    val stress: List<Sample> = emptyList(),
    val heart: List<Sample> = emptyList(),
    /** Steps in one minute, as the band counted them. */
    val bandSteps: List<Sample> = emptyList(),
    val napMinYesterday: Int = 0,
    /** Minutes of walks, runs and rides on a bicycle in seven days; null if trips are not recorded. */
    val activeMinutes: Int? = null,
    val feelsLike: Double? = null,
    /** True during a Ramadan fast, when nothing that asks to eat or drink should be said. */
    val fasting: Boolean = false,
    /** Screen use by day, empty unless the person has let the app see it. */
    val screen: List<ScreenDay> = emptyList(),
)

/** What has happened to one question so far. Days are epoch days. */
data class Asked(
    val day: Long,
    val answer: Int = -1,
    /** Times in a row it was shown before this one and left unanswered. */
    val misses: Int = 0,
    val stopped: Boolean = false,
    /** Epoch minute before which it stays hidden after "later". */
    val laterAt: Long = 0,
    /** Set when the answer took up a suggestion. */
    val tried: Boolean = false,
)

data class CoachMemory(
    val asked: Map<CoachQuestion, Asked> = emptyMap(),
    val off: Set<CoachTopic> = emptySet(),
    val focus: CoachTopic? = null,
) {
    fun shown(question: CoachQuestion, today: LocalDate): CoachMemory {
        val day = today.toEpochDay()
        val before = asked[question]
        if (before?.day == day) return this
        val misses = if (before == null || before.answer >= 0) 0 else before.misses + 1
        return copy(asked = asked + (question to Asked(day, misses = if (misses >= CoachQuestions.MOST_MISSES) 0 else misses)))
    }

    fun answered(question: CoachQuestion, answer: Int, now: Instant, today: LocalDate): CoachMemory {
        val action = question.actions.getOrNull(answer) ?: return this
        val before = shown(question, today).asked.getValue(question)
        val after = if (action == ReplyAction.LATER) {
            before.copy(laterAt = now.epochSecond / 60 + CoachQuestions.LATER_MIN, misses = 0)
        } else {
            before.copy(
                answer = answer, misses = 0, laterAt = 0,
                stopped = action == ReplyAction.STOP,
                tried = action == ReplyAction.TRIED,
            )
        }
        val focus = when (action) {
            ReplyAction.FOCUS_SLEEP -> CoachTopic.SLEEP
            ReplyAction.FOCUS_STRESS -> CoachTopic.STRESS
            ReplyAction.FOCUS_FITNESS -> CoachTopic.ACTIVITY
            else -> this.focus
        }
        return copy(asked = asked + (question to after), focus = focus)
    }

    /** The suggestion taken up yesterday, to be asked about today. */
    fun triedYesterday(today: LocalDate): Pair<CoachQuestion, Int>? = asked.entries
        .firstOrNull { (q, a) -> q != CoachQuestion.DID_YOU && a.tried && a.day == today.toEpochDay() - 1 }
        ?.let { it.key to it.value.answer }

    fun switch(topic: CoachTopic, on: Boolean): CoachMemory = copy(off = if (on) off - topic else off + topic)

    /** One line per question, so it fits in the app's settings. */
    fun encode(): String = buildString {
        append("focus|").append(focus?.name.orEmpty()).append('\n')
        append("off|").append(off.joinToString(",") { it.name }).append('\n')
        asked.forEach { (q, a) ->
            append(listOf(q.name, a.day, a.answer, a.misses, a.stopped, a.laterAt, a.tried).joinToString("|")).append('\n')
        }
    }

    companion object {
        /** Lines that make no sense are passed over. */
        fun decode(text: String): CoachMemory {
            var focus: CoachTopic? = null
            var off = emptySet<CoachTopic>()
            val asked = mutableMapOf<CoachQuestion, Asked>()
            fun topic(name: String) = CoachTopic.entries.firstOrNull { it.name == name }
            text.lineSequence().map { it.split('|') }.forEach { parts ->
                when {
                    parts.size == 2 && parts[0] == "focus" -> focus = topic(parts[1])
                    parts.size == 2 && parts[0] == "off" -> off = parts[1].split(',').mapNotNull(::topic).toSet()
                    parts.size == 7 -> {
                        val q = CoachQuestion.entries.firstOrNull { it.name == parts[0] } ?: return@forEach
                        val day = parts[1].toLongOrNull() ?: return@forEach
                        asked[q] = Asked(
                            day,
                            parts[2].toIntOrNull() ?: -1,
                            parts[3].toIntOrNull() ?: 0,
                            parts[4] == "true",
                            parts[5].toLongOrNull() ?: 0,
                            parts[6] == "true",
                        )
                    }
                }
            }
            return CoachMemory(asked, off, focus)
        }
    }
}

/**
 * The questions of the coach, in the order they are preferred. The number is the row in the
 * question table. Question 14, "How do you feel?", has its own card, and 34 to 39 wait for screen time.
 */
enum class CoachQuestion(
    val number: Int,
    val topic: CoachTopic,
    val time: AskTime,
    val actions: List<ReplyAction>,
    /** Days before it may be asked again. */
    val every: Int = 7,
    val safety: Boolean = false,
) {
    DIZZY_IN_HEAT(29, CoachTopic.HEAT_WATER, AskTime.DAY, listOf(ReplyAction.NONE, ReplyAction.NONE), safety = true),
    DRIVE_CAREFULLY(13, CoachTopic.SLEEP, AskTime(5, 16), listOf(ReplyAction.NONE, ReplyAction.NONE), safety = true),
    DID_YOU(42, CoachTopic.HABITS, AskTime.ANY, listOf(ReplyAction.NONE, ReplyAction.NONE, ReplyAction.NONE), every = 1),
    MONTH_OF_BAD_SLEEP(3, CoachTopic.SLEEP, AskTime.EVENING, listOf(ReplyAction.REPORT, ReplyAction.NONE)),
    MONTH_TIRED(16, CoachTopic.MOOD, AskTime.EVENING, listOf(ReplyAction.REPORT, ReplyAction.NONE)),
    TIRED_DESPITE_SLEEP(11, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.NONE, ReplyAction.NONE, ReplyAction.NONE)),
    LONG_BAD_SLEEP(2, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.NONE, ReplyAction.TRIED, ReplyAction.NONE)),
    NOT_RECOVERED(17, CoachTopic.BODY, AskTime.MORNING, listOf(ReplyAction.NONE, ReplyAction.NONE)),
    REST_AFTER_EFFORT(27, CoachTopic.ACTIVITY, AskTime.MORNING, listOf(ReplyAction.NONE, ReplyAction.NONE)),
    NOT_GOOD_FOR_DAYS(20, CoachTopic.STRESS, AskTime.EVENING, listOf(ReplyAction.NONE, ReplyAction.TRIED)),
    THREE_SHORT_NIGHTS(1, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.TRIED, ReplyAction.TRIED, ReplyAction.TRIED)),
    THREE_TIRED_DAYS(15, CoachTopic.MOOD, AskTime.MORNING, listOf(ReplyAction.TRIED, ReplyAction.TRIED, ReplyAction.NONE)),
    STRESSED_NOW(19, CoachTopic.STRESS, AskTime.DAY, listOf(ReplyAction.BREATHE, ReplyAction.NONE)),
    BUSY_AFTERNOONS(18, CoachTopic.STRESS, AskTime.EVENING, listOf(ReplyAction.TRIED, ReplyAction.TRIED, ReplyAction.NONE)),
    FEELING_HOT(28, CoachTopic.HEAT_WATER, AskTime(5, 14), listOf(ReplyAction.NONE, ReplyAction.NONE)),
    BROKEN_SLEEP(5, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.TRIED, ReplyAction.TRIED, ReplyAction.NONE)),
    SCREEN_AT_NIGHT(45, CoachTopic.SCREEN, AskTime.MORNING, listOf(ReplyAction.TRIED, ReplyAction.NONE, ReplyAction.STOP)),
    SCREEN_A_LOT(44, CoachTopic.SCREEN, AskTime.DAY, listOf(ReplyAction.TRIED, ReplyAction.NONE, ReplyAction.STOP)),
    BAD_NIGHT(9, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.TRIED, ReplyAction.NONE)),
    LONG_NAP(12, CoachTopic.SLEEP, AskTime.DAY, listOf(ReplyAction.TRIED, ReplyAction.NONE)),
    LATE_LAST_NIGHT(8, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.TRIED, ReplyAction.NONE)),
    UNEVEN_BEDTIME(4, CoachTopic.SLEEP, AskTime.EVENING, listOf(ReplyAction.BED_AT_23, ReplyAction.BED_AT_24, ReplyAction.NONE)),
    LATE_ON_DAYS_OFF(7, CoachTopic.SLEEP, AskTime.EVENING, listOf(ReplyAction.TRIED, ReplyAction.NONE)),
    SMOKE_BEFORE_BED(10, CoachTopic.SLEEP, AskTime.EVENING, listOf(ReplyAction.STOP, ReplyAction.STOP, ReplyAction.STOP), every = ONCE),
    SITTING_LONG(22, CoachTopic.ACTIVITY, AskTime(9, 20), listOf(ReplyAction.NONE, ReplyAction.LATER, ReplyAction.NONE)),
    LITTLE_WATER(30, CoachTopic.HEAT_WATER, AskTime(15, 20), listOf(ReplyAction.NONE, ReplyAction.NONE)),
    NO_NIGHT_DATA(40, CoachTopic.BAND, AskTime.MORNING, listOf(ReplyAction.NONE, ReplyAction.NONE, ReplyAction.BAND)),
    WEIGH_TODAY(31, CoachTopic.WEIGHT, AskTime.MORNING, listOf(ReplyAction.WEIGH, ReplyAction.NONE, ReplyAction.STOP)),
    WEIGHT_UP(32, CoachTopic.WEIGHT, AskTime.EVENING, listOf(ReplyAction.TRIED, ReplyAction.STOP), every = 28),
    WEIGHT_DOWN(33, CoachTopic.WEIGHT, AskTime.EVENING, listOf(ReplyAction.NONE, ReplyAction.NONE), every = 28),
    SLEPT_BETTER(6, CoachTopic.SLEEP, AskTime.MORNING, listOf(ReplyAction.NONE, ReplyAction.NONE, ReplyAction.NONE)),
    GOAL_REACHED(24, CoachTopic.ACTIVITY, AskTime.EVENING, listOf(ReplyAction.NONE, ReplyAction.NONE)),
    WALKED_LESS(23, CoachTopic.ACTIVITY, AskTime.EVENING, listOf(ReplyAction.TRIED, ReplyAction.TRIED)),
    EARLIER_NIGHTS_HELP(41, CoachTopic.HABITS, AskTime.ANY, listOf(ReplyAction.TRIED, ReplyAction.NONE), every = 28),
    ACTIVE_TIME(25, CoachTopic.ACTIVITY, AskTime.ANY, listOf(ReplyAction.TRIED, ReplyAction.NONE)),
    MUSCLES(26, CoachTopic.ACTIVITY, AskTime.ANY, listOf(ReplyAction.NONE, ReplyAction.TRIED), every = 30),
    FIRST_GOAL(43, CoachTopic.GOAL, AskTime.ANY, listOf(ReplyAction.FOCUS_SLEEP, ReplyAction.FOCUS_STRESS, ReplyAction.FOCUS_FITNESS), every = 90),
    GOOD_THING(21, CoachTopic.STRESS, AskTime.NIGHT, listOf(ReplyAction.NONE, ReplyAction.NONE, ReplyAction.NONE), every = 3),
}

private const val ONCE = 36_500

/** Decides which question to put to the person now, if any. It runs on the phone. */
object CoachQuestions {
    /** Messages in one day; a safety message is shown even past this. */
    const val MOST_A_DAY = 2
    const val MOST_MISSES = 3
    const val PAUSE_DAYS = 30L
    const val LATER_MIN = 30L

    private const val SHORT = 60
    private const val HOT = 35.0
    private const val VERY_HOT = 38.0

    /** A sign of illness from heat is still asked about while fasting; these two are not. */
    private val ASKS_TO_DRINK = setOf(CoachQuestion.LITTLE_WATER, CoachQuestion.FEELING_HOT)
    private const val TIRED = 2
    private const val LATE_SCREEN = 45
    private const val MUCH_SCREEN = 6 * 60

    private fun screenYesterday(data: CoachData) = data.screen.firstOrNull { it.date == data.today.minusDays(1) }

    /** The one to show now: first whatever is already open today, then the next that is due. */
    fun next(data: CoachData, memory: CoachMemory, now: Instant): CoachQuestion? {
        val today = data.today.toEpochDay()
        val hour = data.minute / 60
        fun usable(q: CoachQuestion) = q.topic !in memory.off && hour >= q.time.from && hour < q.time.until &&
            !(data.fasting && q in ASKS_TO_DRINK)

        val open = CoachQuestion.entries.filter {
            val a = memory.asked[it]
            a != null && a.day == today && a.answer < 0 && a.laterAt <= now.epochSecond / 60 && usable(it) && holds(it, data, memory)
        }
        val shownToday = memory.asked.values.count { it.day == today }
        val due = CoachQuestion.entries.filter { usable(it) && isDue(it, memory, today) && holds(it, data, memory) }

        due.firstOrNull { it.safety }?.let { return it }
        open.firstOrNull()?.let { return it }
        if (shownToday >= MOST_A_DAY) return null
        // Two questions about the same thing on one day would only repeat each other.
        val had = memory.asked.entries.filter { it.value.day == today && !it.key.safety }.map { it.key.topic }.toSet()
        val fresh = due.filter { it.topic !in had }
        return fresh.firstOrNull { it.topic == memory.focus } ?: fresh.firstOrNull()
    }

    private fun isDue(q: CoachQuestion, memory: CoachMemory, today: Long): Boolean {
        val a = memory.asked[q] ?: return true
        if (a.stopped || a.day >= today) return false
        val unanswered = if (a.answer < 0) a.misses + 1 else 0
        val wait = if (unanswered >= MOST_MISSES) PAUSE_DAYS else q.every.toLong()
        return today - a.day >= wait
    }

    private fun holds(q: CoachQuestion, data: CoachData, memory: CoachMemory): Boolean {
        val today = data.today
        val byDate = data.days.associateBy { it.date }
        fun day(back: Long) = byDate[today.minusDays(back)]
        fun last(n: Int) = (0L until n).mapNotNull { day(it) }
        fun short(d: DaySummary, by: Int = SHORT) = d.asleepMin?.let { it <= data.needMin - by } == true
        fun tired(back: Long) = data.feelings[today.minusDays(back)]?.let { it <= TIRED } == true
        fun tiredIn(n: Int) = (0L until n).count { tired(it) }

        /** Minutes after noon, so that bedtimes on both sides of midnight compare. */
        fun clock(time: Instant) = time.atZone(data.zone).toLocalTime().let { (it.hour * 60 + it.minute + 720) % 1440 }
        fun before(value: (DaySummary) -> Int?) =
            (1L..28L).mapNotNull { day(it)?.let(value) }.takeIf { it.size >= 7 }?.sorted()?.let { it[it.size / 2] }

        fun lateBy(): Int? {
            val bed = day(0)?.bedTime ?: return null
            val usual = before { it.bedTime?.let(::clock) } ?: return null
            return clock(bed) - usual
        }

        fun awakeMore(back: Long, usual: Int, by: Int) = day(back)?.awakeMin?.let { it >= usual + by } == true

        fun weightChange(): Double? {
            val (date, kg) = data.weights.lastOrNull() ?: return null
            if (date.isBefore(today.minusDays(7))) return null
            val then = data.weights.lastOrNull { it.first <= date.minusDays(21) && it.first >= date.minusDays(42) } ?: return null
            return kg - then.second
        }

        fun recent(samples: List<Sample>, minutes: Long): List<Sample> {
            val end = today.atStartOfDay(data.zone).toInstant().plusSeconds(data.minute * 60L)
            val start = end.minusSeconds(minutes * 60)
            return samples.filter { !it.time.isBefore(start) && !it.time.isAfter(end.plusSeconds(60)) }
        }

        return when (q) {
            CoachQuestion.DIZZY_IN_HEAT -> (data.feelsLike ?: 0.0) >= VERY_HOT && data.minute / 60 >= 11
            CoachQuestion.DRIVE_CAREFULLY -> day(0)?.asleepMin?.let { it < 300 } == true
            CoachQuestion.DID_YOU -> memory.triedYesterday(today) != null
            CoachQuestion.MONTH_OF_BAD_SLEEP -> {
                val nights = last(30).filter { it.asleepMin != null }
                nights.size >= 20 && nights.count { short(it) } * 2 > nights.size
            }
            CoachQuestion.MONTH_TIRED -> tiredIn(28) >= 15
            CoachQuestion.TIRED_DESPITE_SLEEP -> {
                val slept = last(7).mapNotNull { it.asleepMin }
                slept.size >= 4 && slept.average() >= data.needMin - 30 && tiredIn(7) >= 4
            }
            CoachQuestion.LONG_BAD_SLEEP -> day(0)?.asleepMin != null && last(14).count { short(it) } >= 10
            CoachQuestion.NOT_RECOVERED -> (0L..1L).all { back ->
                val date = today.minusDays(back)
                HealthMonitor.check(date, data.days, 2.0) { it.sleepHr }.status == VitalStatus.ABOVE ||
                    HealthMonitor.check(date, data.days, 3.0) { it.hrvMs }.status == VitalStatus.BELOW
            }
            CoachQuestion.REST_AFTER_EFFORT -> {
                val load = day(1)?.load
                val usual = LoadTarget.usual(today.minusDays(1), data.days)
                load != null && usual != null && load >= usual * 1.3 &&
                    (RecoveryScore.compute(today, data.days, data.needMin) as? Recovery.Ready)?.band == Band.LOW
            }
            CoachQuestion.NOT_GOOD_FOR_DAYS -> tiredIn(7) >= 5
            CoachQuestion.THREE_SHORT_NIGHTS -> (0L..2L).all { back -> day(back)?.let { short(it) } == true }
            CoachQuestion.THREE_TIRED_DAYS -> (0L..2L).all(::tired) || (1L..3L).all(::tired) && today !in data.feelings
            CoachQuestion.STRESSED_NOW -> {
                val now = recent(data.stress, 15)
                now.size >= 5 && now.map { it.value }.average() >= 60 && recent(data.bandSteps, 15).sumOf { it.value } < 50
            }
            CoachQuestion.BUSY_AFTERNOONS -> {
                val afternoons = data.stress
                    .map { it.time.atZone(data.zone) to it.value }
                    .filter { it.first.hour in 14..17 }
                    .groupBy({ it.first.toLocalDate() }, { it.second })
                (0L..2L).all { back ->
                    val values = afternoons[today.minusDays(back)].orEmpty()
                    values.size >= 30 && values.average() >= 60
                }
            }
            CoachQuestion.FEELING_HOT -> (data.feelsLike ?: 0.0) >= HOT
            CoachQuestion.BROKEN_SLEEP -> before { it.awakeMin }?.let { usual -> (0L..2L).all { awakeMore(it, usual, 30) } } == true
            CoachQuestion.BAD_NIGHT -> day(0)?.let { short(it, 120) } == true ||
                before { it.awakeMin }?.let { awakeMore(0, it, 45) } == true
            CoachQuestion.LONG_NAP -> data.napMinYesterday >= 60 && (lateBy() ?: 0) >= 60
            CoachQuestion.LATE_LAST_NIGHT -> (lateBy() ?: 0) >= 60
            CoachQuestion.UNEVEN_BEDTIME -> {
                val times = last(7).mapNotNull { it.bedTime?.let(::clock) }
                times.size >= 5 && times.max() - times.min() > 90
            }
            CoachQuestion.LATE_ON_DAYS_OFF -> {
                // Friday is taken as the day off.
                fun woke(d: DaySummary) = d.wakeTime?.atZone(data.zone)?.toLocalTime()?.let { it.hour * 60 + it.minute }
                val past = (0L..27L).mapNotNull { day(it) }
                val usual = past.filter { it.date.dayOfWeek != DayOfWeek.FRIDAY }.mapNotNull(::woke)
                    .takeIf { it.size >= 7 }?.sorted()?.let { it[it.size / 2] }
                val off = past.filter { it.date.dayOfWeek == DayOfWeek.FRIDAY }.mapNotNull(::woke).take(3)
                usual != null && off.size == 3 && off.all { it >= usual + 120 }
            }
            CoachQuestion.SMOKE_BEFORE_BED -> day(0)?.asleepMin != null && last(7).count { short(it) } >= 4
            CoachQuestion.SITTING_LONG -> {
                // Only when the band was on and has been read for the whole stretch.
                val beats = recent(data.heart, 120)
                val end = today.atStartOfDay(data.zone).toInstant().plusSeconds(data.minute * 60L)
                beats.size >= 40 && beats.any { it.time.isAfter(end.minusSeconds(20 * 60)) } &&
                    beats.any { it.time.isBefore(end.minusSeconds(100 * 60)) } &&
                    recent(data.bandSteps, 120).sumOf { it.value } < 100
            }
            CoachQuestion.SCREEN_AT_NIGHT -> screenYesterday(data)?.let { it.lateMinutes >= LATE_SCREEN } == true
            CoachQuestion.SCREEN_A_LOT -> screenYesterday(data)?.let { it.minutes >= MUCH_SCREEN } == true
            CoachQuestion.LITTLE_WATER -> data.logsWater && data.waterToday < 1000
            CoachQuestion.NO_NIGHT_DATA -> day(0)?.asleepMin == null && day(1)?.asleepMin == null &&
                (2L..14L).any { day(it)?.asleepMin != null }
            CoachQuestion.WEIGH_TODAY -> data.weights.lastOrNull()?.first?.let { it <= today.minusDays(7) } == true
            CoachQuestion.WEIGHT_UP -> (weightChange() ?: 0.0) >= 2.0
            CoachQuestion.WEIGHT_DOWN -> (weightChange() ?: 0.0) <= -2.0
            CoachQuestion.SLEPT_BETTER -> {
                val now = (0L..6L).mapNotNull { day(it)?.asleepMin }
                val earlier = (7L..13L).mapNotNull { day(it)?.asleepMin }
                day(0)?.asleepMin != null && now.size >= 4 && earlier.size >= 4 && now.average() >= earlier.average() + 30
            }
            CoachQuestion.GOAL_REACHED -> data.stepGoal > 0 && (day(0)?.steps ?: 0) >= data.stepGoal
            CoachQuestion.WALKED_LESS -> {
                val steps = (1L..7L).mapNotNull { day(it)?.steps }
                steps.size >= 4 && steps.average() < data.stepGoal / 2.0
            }
            CoachQuestion.EARLIER_NIGHTS_HELP -> {
                val nights = (0L..27L).mapNotNull { back ->
                    val bed = day(back)?.bedTime ?: return@mapNotNull null
                    val feel = data.feelings[today.minusDays(back)] ?: return@mapNotNull null
                    clock(bed) to feel
                }.sortedBy { it.first }
                nights.size >= 14 && nights.take(nights.size / 2).map { it.second }.average() >=
                    nights.takeLast(nights.size / 2).map { it.second }.average() + 0.5
            }
            CoachQuestion.ACTIVE_TIME -> data.activeMinutes?.let { it < 150 } == true
            CoachQuestion.MUSCLES -> data.days.count { !it.isEmpty } >= 7
            CoachQuestion.FIRST_GOAL -> true
            CoachQuestion.GOOD_THING -> true
        }
    }
}
