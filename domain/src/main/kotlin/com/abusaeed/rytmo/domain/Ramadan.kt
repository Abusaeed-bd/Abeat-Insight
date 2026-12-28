package com.abusaeed.rytmo.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** The two times of a fasting day, in minutes after midnight, as the person sets them. */
data class FastTimes(val sehriEnds: Int, val iftar: Int) {
    fun fasting(minute: Int) = minute >= sehriEnds && minute < iftar

    /** Minutes left until iftar, or null outside the fast. */
    fun minutesToIftar(minute: Int): Int? = if (fasting(minute)) iftar - minute else null

    /** When the present, or the last, time for eating and drinking began. */
    fun openedAt(now: LocalDateTime): LocalDateTime {
        val opened = now.toLocalDate().atStartOfDay().plusMinutes(iftar.toLong())
        return if (now.isBefore(opened)) opened.minusDays(1) else opened
    }

    /**
     * Minutes slept for [date] up to the end of sehri, and after it. [asleep] holds only the
     * spans of the night that belongs to that day.
     */
    fun split(asleep: List<Span>, date: LocalDate, zone: ZoneId): Pair<Int, Int> {
        val cut = date.atStartOfDay().plusMinutes(sehriEnds.toLong()).atZone(zone).toInstant()
        var before = 0L
        var after = 0L
        Summarizer.merge(asleep).forEach {
            if (it.start.isBefore(cut)) before += Duration.between(it.start, minOf(it.end, cut)).seconds
            if (it.end.isAfter(cut)) after += Duration.between(maxOf(it.start, cut), it.end).seconds
        }
        return (before / 60).toInt() to (after / 60).toInt()
    }
}
