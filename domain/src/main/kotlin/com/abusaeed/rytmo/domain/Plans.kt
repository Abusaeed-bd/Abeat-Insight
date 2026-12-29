package com.abusaeed.rytmo.domain

import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Tonight's sleep need, built from parts that can each be shown. A draft, not a medical measure.
 *
 * need = usual need + extra for the day's load + catch-up for sleep owed - nap
 */
data class SleepPlan(val base: Int, val load: Int, val catchUp: Int, val nap: Int) {
    val total: Int get() = maxOf(base + load + catchUp - nap, base - MOST_OFF)

    companion object {
        private const val FREE_LOAD = 8.0
        private const val MINUTES_PER_POINT = 4.0
        private const val MOST_FOR_LOAD = 45
        private const val MOST_FOR_NAP = 90
        private const val MOST_OFF = 60

        /** [day] is the day now ending, the one before the night being planned. */
        fun forNight(
            day: LocalDate,
            days: List<DaySummary>,
            baseMin: Int,
            sleep: List<SleepSession>,
            zone: ZoneId,
        ): SleepPlan {
            val load = days.firstOrNull { it.date == day }?.load ?: 0.0
            val extra = ((load - FREE_LOAD) * MINUTES_PER_POINT).roundToInt().coerceIn(0, MOST_FOR_LOAD)
            return SleepPlan(
                baseMin, extra, SleepAnalysis.catchUp(day, days, baseMin),
                minOf(napMinutes(day, sleep, zone), MOST_FOR_NAP),
            )
        }

        /** Minutes slept in sessions that began between noon and six in the evening. */
        fun napMinutes(day: LocalDate, sleep: List<SleepSession>, zone: ZoneId): Int {
            val from = day.atTime(12, 0).atZone(zone).toInstant()
            val until = day.atTime(18, 0).atZone(zone).toInstant()
            val naps = Sources.preferredSleep(
                sleep.filter { it.end.isAfter(it.start) && !it.start.isBefore(from) && it.start.isBefore(until) },
            )
            val asleep = naps.flatMap { nap ->
                val stages = nap.stages.filter {
                    it.end.isAfter(it.start) && it.type != StageType.AWAKE && it.type != StageType.UNKNOWN
                }
                if (nap.stages.isEmpty()) listOf(Span(nap.start, nap.end)) else stages.map { Span(it.start, it.end) }
            }
            return (Summarizer.merge(asleep).sumOf { Duration.between(it.start, it.end).seconds } / 60).toInt()
        }
    }
}

/**
 * When to be in bed tonight, in minutes of the day. [goal] gives all the sleep needed before the
 * wake time. Someone who usually falls asleep much later is not sent there in one go: [at] is then
 * half an hour before [usual], and moves on as the usual time does.
 */
data class Bedtime(val at: Int, val goal: Int, val usual: Int?) {
    val isStep: Boolean get() = at != goal

    companion object {
        const val STEP = 30
        const val MIN_NIGHTS = 5
        private const val NIGHTS = 14L
        private const val DAY = 1440
        private const val NOON = 720

        /** [day] is the day now ending; [chosen] is a bedtime the person picked, which is kept as it is. */
        fun tonight(day: LocalDate, days: List<DaySummary>, wakeAt: Int, needMin: Int, zone: ZoneId, chosen: Int? = null): Bedtime {
            val usual = usual(day, days, zone)
            if (chosen != null) return Bedtime(chosen, chosen, usual)
            val goal = Reminders.bedtime(wakeAt, needMin)
            if (usual == null) return Bedtime(goal, goal, null)
            // How much later than the goal, across midnight; negative when already earlier.
            val later = (usual - goal + NOON).mod(DAY) - NOON
            if (later <= STEP) return Bedtime(goal, goal, usual)
            return Bedtime(((usual - STEP).mod(DAY)) / 5 * 5, goal, usual)
        }

        /** The middle bedtime of the last two weeks. */
        fun usual(day: LocalDate, days: List<DaySummary>, zone: ZoneId): Int? {
            val times = days
                .filter { !it.date.isAfter(day) && it.date.isAfter(day.minusDays(NIGHTS)) }
                .mapNotNull { it.bedTime }
                // Counted from noon, so that 11 pm and 1 am lie next to each other.
                .map { (it.atZone(zone).toLocalTime().toSecondOfDay() / 60 - NOON).mod(DAY) }
                .sorted()
            if (times.size < MIN_NIGHTS) return null
            val middle = times.size / 2
            val value = if (times.size % 2 == 1) times[middle] else (times[middle - 1] + times[middle]) / 2
            return (value + NOON).mod(DAY)
        }

        /** Whether the clock has already passed [bedtime] this night. */
        fun isPast(now: Int, bedtime: Int): Boolean = (now - NOON).mod(DAY) > (bedtime - NOON).mod(DAY)
    }
}

/** How much load suits a day, from the person's own usual load and, if known, Recovery. */
data class LoadTarget(val low: Double, val high: Double, val usual: Double, val fromRecovery: Boolean) {
    companion object {
        const val MIN_DAYS = 7

        /** A usual load near zero would give a target of nothing, so it is not taken below this. */
        private const val LEAST_USUAL = 4.0

        /** Middle value of the loads of the 28 days before [date]; null with fewer than [MIN_DAYS]. */
        fun usual(date: LocalDate, days: List<DaySummary>): Double? {
            val loads = days
                .filter { it.date.isBefore(date) && !it.date.isBefore(date.minusDays(RecoveryScore.WINDOW_DAYS)) }
                .mapNotNull { it.load }
                .sorted()
            if (loads.size < MIN_DAYS) return null
            val middle = loads.size / 2
            return if (loads.size % 2 == 1) loads[middle] else (loads[middle - 1] + loads[middle]) / 2
        }

        fun daily(date: LocalDate, days: List<DaySummary>, needMin: Int): LoadTarget? {
            val usual = usual(date, days) ?: return null
            val band = (RecoveryScore.compute(date, days, needMin) as? Recovery.Ready)?.band
            val (low, high) = when (band) {
                Band.GOOD -> 1.0 to 1.3
                Band.MODERATE -> 0.8 to 1.05
                Band.LOW -> 0.4 to 0.75
                null -> 0.8 to 1.1
            }
            return range(usual, low, high, band != null)
        }

        /** For the average day of a week that starts on [from], compared with the time before it. */
        fun weekly(from: LocalDate, days: List<DaySummary>): LoadTarget? {
            val usual = usual(from, days) ?: return null
            return range(usual, 0.9, 1.15, false)
        }

        private fun range(usual: Double, low: Double, high: Double, fromRecovery: Boolean): LoadTarget {
            val base = maxOf(usual, LEAST_USUAL)
            return LoadTarget(minOf(base * low, 19.0), minOf(base * high, Load.SCALE), usual, fromRecovery)
        }
    }
}

enum class Resilience { STRONG, STEADY, STRAINED }

sealed interface ResilienceResult {
    /** [signals], [sleep] and [regular] are 0..100; [regular] is null without enough bed times. */
    data class Ready(val level: Resilience, val score: Int, val signals: Int, val sleep: Int, val regular: Int?) :
        ResilienceResult

    data class Learning(val nights: Int, val required: Int) : ResilienceResult
}

/**
 * How well the body has been holding up over the last two weeks. A draft, not a medical measure.
 *
 * score = 50% signals + 35% sleep + 15% regular timing, where
 *   signals = share of nights with sleeping HR not above and HRV not below your own usual range
 *   sleep   = average of asleep / need
 */
object ResilienceScore {
    const val REQUIRED_NIGHTS = 10
    private const val WINDOW = 14L

    fun compute(today: LocalDate, days: List<DaySummary>, needMin: Int, zone: ZoneId): ResilienceResult {
        val judged = mutableListOf<Boolean>()
        val slept = mutableListOf<Double>()
        for (back in 0 until WINDOW) {
            val date = today.minusDays(back)
            val heart = HealthMonitor.check(date, days, 2.0) { it.sleepHr }.status
            val variability = HealthMonitor.check(date, days, 3.0) { it.hrvMs }.status
            val unknown = setOf(VitalStatus.MISSING, VitalStatus.LEARNING)
            if (heart in unknown || variability in unknown) continue
            judged += heart != VitalStatus.ABOVE && variability != VitalStatus.BELOW
            days.firstOrNull { it.date == date }?.asleepMin?.let { slept += minOf(it.toDouble() / needMin, 1.0) }
        }
        if (judged.size < REQUIRED_NIGHTS || slept.isEmpty()) {
            return ResilienceResult.Learning(judged.size, REQUIRED_NIGHTS)
        }
        val signals = (judged.count { it } * 100.0 / judged.size).roundToInt()
        val sleep = (slept.average() * 100).roundToInt()
        val regular = SleepAnalysis.consistency(today, days, zone)
        val score = if (regular == null) {
            (0.6 * signals + 0.4 * sleep).roundToInt()
        } else {
            (0.5 * signals + 0.35 * sleep + 0.15 * regular).roundToInt()
        }
        val level = when {
            score >= 75 -> Resilience.STRONG
            score >= 55 -> Resilience.STEADY
            else -> Resilience.STRAINED
        }
        return ResilienceResult.Ready(level, score, signals, sleep, regular)
    }
}
