package com.abusaeed.rytmo.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** One measure over the last seven days, oldest first; a day with nothing recorded is null. */
data class WeekFigure(val days: List<Double?>, val average: Double?, val usual: Double?)

/**
 * The last seven bedtimes in minutes from midnight, so 11 pm is -60 and 1 am is 60.
 * [spread] is the time between the earliest and the latest.
 */
data class WeekBed(val days: List<Int?>, val average: Int?, val spread: Int?)

/** The week as the first page shows it: averages, never a day with no reading counted as zero. */
object Week {
    const val DAYS = 7
    private const val BEFORE = 28
    private const val MIN_BEFORE = 7

    /** A night shorter than this is a nap or a broken record, not a bedtime. */
    private const val SHORTEST_NIGHT = 180
    private const val DAY = 1440
    private const val NOON = 720

    fun figure(today: LocalDate, days: List<DaySummary>, what: Measure, needMin: Int): WeekFigure {
        val recent = Compare.daily(today, days, what, DAYS, needMin).map { it.second }
        val before = Compare.daily(today.minusDays(DAYS.toLong()), days, what, BEFORE, needMin).mapNotNull { it.second }
        val known = recent.filterNotNull()
        return WeekFigure(
            recent,
            if (known.size >= Compare.minimum(DAYS)) known.average() else null,
            if (before.size >= MIN_BEFORE) before.average() else null,
        )
    }

    fun bedtimes(today: LocalDate, days: List<DaySummary>, zone: ZoneId): WeekBed {
        val byDate = days.associateBy { it.date }
        val times = (DAYS - 1 downTo 0).map { back ->
            byDate[today.minusDays(back.toLong())]
                ?.takeIf { (it.asleepMin ?: 0) >= SHORTEST_NIGHT }
                ?.bedTime?.let { fromMidnight(it, zone) }
        }
        val known = times.filterNotNull()
        val enough = known.size >= Compare.minimum(DAYS)
        return WeekBed(
            times,
            if (enough) known.average().roundToInt() else null,
            if (enough) known.max() - known.min() else null,
        )
    }

    private fun fromMidnight(time: Instant, zone: ZoneId): Int {
        val minute = time.atZone(zone).toLocalTime().toSecondOfDay() / 60
        return (minute + NOON).mod(DAY) - NOON
    }

    /**
     * Readings of [from] until [to] gathered into [parts] equal pieces, each the average of what
     * falls in it and null where nothing does. For the small lines on the first page.
     */
    fun pieces(samples: List<Pair<Instant, Double>>, from: Instant, to: Instant, parts: Int): List<Double?> {
        val span = to.epochSecond - from.epochSecond
        if (span <= 0 || parts <= 0) return emptyList()
        val found = samples.filter { it.first >= from && it.first <= to }
            .groupBy { ((it.first.epochSecond - from.epochSecond) * parts / span).toInt().coerceAtMost(parts - 1) }
        return (0 until parts).map { i -> found[i]?.map { it.second }?.average() }
    }

    /** [values] joined into [parts] neighbouring groups, each averaged over what it has. */
    fun groups(values: List<Double?>, parts: Int): List<Double?> {
        if (values.size <= parts) return values
        return (0 until parts).map { i ->
            values.subList(i * values.size / parts, (i + 1) * values.size / parts)
                .filterNotNull().takeIf { it.isNotEmpty() }?.average()
        }
    }
}
