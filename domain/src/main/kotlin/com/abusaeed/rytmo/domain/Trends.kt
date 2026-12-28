package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.sqrt

/** One walk with the heart rate measured during it. */
data class WalkEffort(val date: LocalDate, val metres: Double, val movingSec: Long, val heart: Int) {
    /** How far one heartbeat carries the walker. It rises as walking gets easier. */
    val metresPerBeat: Double get() = metres / (heart * movingSec / 60.0)
}

data class WalkTrendResult(val now: Double, val before: Double?, val walks: Int) {
    /** 1 better, -1 worse, 0 about the same, null with nothing to compare. */
    val direction: Int?
        get() = before?.let { if (abs(now - it) < it * 0.03) 0 else if (now > it) 1 else -1 }
}

object WalkTrend {
    const val MIN_WALKS = 3
    private const val MIN_SECONDS = 600L
    private const val MIN_METRES = 700.0
    private val WALKING_SPEED = 0.6..2.2
    private const val WINDOW = 28L

    /** Short strolls, pauses and rides recorded as walks tell nothing about fitness. */
    fun usable(walk: WalkEffort) = walk.movingSec >= MIN_SECONDS && walk.metres >= MIN_METRES &&
        walk.metres / walk.movingSec in WALKING_SPEED && walk.heart in 60..200

    fun of(today: LocalDate, walks: List<WalkEffort>): WalkTrendResult? {
        fun values(from: LocalDate, to: LocalDate) =
            walks.filter { usable(it) && !it.date.isBefore(from) && !it.date.isAfter(to) }.map { it.metresPerBeat }
        val recent = values(today.minusDays(WINDOW - 1), today)
        if (recent.size < MIN_WALKS) return null
        val earlier = values(today.minusDays(WINDOW * 3 - 1), today.minusDays(WINDOW))
        return WalkTrendResult(middle(recent), earlier.takeIf { it.size >= MIN_WALKS }?.let(::middle), recent.size)
    }

    private fun middle(values: List<Double>): Double {
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }
}

enum class DriftMeasure { SLEEP_HR, HRV, SLEEP, STEPS }

/** A week that has moved away from the four weeks before it. */
data class Drift(val measure: DriftMeasure, val recent: Double, val usual: Double)

/**
 * Looks for slow changes that no single night shows. Only the direction worth a second look is
 * reported: sleeping heart rate up; HRV, sleep and steps down. It says nothing about why.
 */
object Drifts {
    private const val RECENT = 7L
    private const val BEFORE = 28L
    private const val MIN_RECENT = 5
    private const val MIN_BEFORE = 14

    fun of(today: LocalDate, days: List<DaySummary>): List<Drift> = DriftMeasure.entries.mapNotNull { measure ->
        // Today's steps are not finished.
        val end = if (measure == DriftMeasure.STEPS) today.minusDays(1) else today
        val cut = end.minusDays(RECENT - 1)
        fun values(from: LocalDate, to: LocalDate) =
            days.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }.mapNotNull {
                when (measure) {
                    DriftMeasure.SLEEP_HR -> it.sleepHr
                    DriftMeasure.HRV -> it.hrvMs
                    DriftMeasure.SLEEP -> it.asleepMin?.toDouble()
                    DriftMeasure.STEPS -> it.steps?.toDouble()
                }
            }
        val recent = values(cut, end)
        val before = values(cut.minusDays(BEFORE), cut.minusDays(1))
        if (recent.size < MIN_RECENT || before.size < MIN_BEFORE) return@mapNotNull null
        val usual = before.average()
        val spread = sqrt(before.sumOf { (it - usual) * (it - usual) } / (before.size - 1))
        val floor = when (measure) {
            DriftMeasure.SLEEP_HR -> 3.0
            DriftMeasure.HRV -> 6.0
            DriftMeasure.SLEEP -> 45.0
            DriftMeasure.STEPS -> 1500.0
        }
        val now = recent.average()
        val moved = if (measure == DriftMeasure.SLEEP_HR) now - usual else usual - now
        if (moved >= maxOf(floor, spread * 0.8)) Drift(measure, now, usual) else null
    }
}

/** The averages of one calendar month. */
data class MonthStats(
    val month: YearMonth,
    /** Days with any reading. */
    val days: Int,
    val values: Map<Measure, Double?>,
    val longestSleep: DaySummary?,
    val mostSteps: DaySummary?,
)

object Months {
    private const val MIN_DAYS = 3

    /** Every month that has data, newest first. */
    fun available(days: List<DaySummary>): List<YearMonth> =
        days.filterNot { it.isEmpty }.map { YearMonth.from(it.date) }.distinct().sortedDescending()

    fun of(month: YearMonth, days: List<DaySummary>, needMin: Int, today: LocalDate): MonthStats {
        val inMonth = days.filter { YearMonth.from(it.date) == month && !it.isEmpty }
        val last = minOf(month.atEndOfMonth(), today)
        val length = last.dayOfMonth
        val values = Measure.entries.associateWith { what ->
            // Compare.daily leaves today out of steps and load, so it is asked from a day later.
            val whole = what == Measure.STEPS || what == Measure.LOAD
            val end = if (whole && last.isBefore(today)) last.plusDays(1) else last
            val count = if (whole && !last.isBefore(today)) length - 1 else length
            val found = if (count <= 0) emptyList() else Compare.daily(end, days, what, count, needMin).mapNotNull { it.second }
            found.takeIf { it.size >= MIN_DAYS }?.average()
        }
        return MonthStats(
            month, inMonth.size, values,
            inMonth.filter { it.asleepMin != null }.maxByOrNull { it.asleepMin!! },
            inMonth.filter { it.steps != null && it.date.isBefore(today) }.maxByOrNull { it.steps!! },
        )
    }
}
