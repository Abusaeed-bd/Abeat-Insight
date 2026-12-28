package com.abusaeed.rytmo.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The screen coming on or going off. */
data class ScreenChange(val time: Instant, val on: Boolean)

/** One day of screen use. A day runs from 4 in the morning, the same as everywhere in the app. */
data class ScreenDay(val date: LocalDate, val minutes: Int, val lateMinutes: Int)

object ScreenTime {
    /** From 11 at night until the day turns. */
    private const val LATE_FROM = 23

    fun days(changes: List<ScreenChange>, zone: ZoneId, now: Instant): List<ScreenDay> {
        val spans = mutableListOf<Span>()
        var since: Instant? = null
        changes.sortedBy { it.time }.forEach { change ->
            val start = since
            if (change.on) {
                if (start == null) since = change.time
            } else if (start != null) {
                spans += Span(start, change.time)
                since = null
            }
        }
        since?.let { if (now.isAfter(it)) spans += Span(it, now) }
        if (spans.isEmpty()) return emptyList()

        fun dayOf(time: Instant) = time.atZone(zone).minusHours(AppDay.TURNS_AT.toLong()).toLocalDate()
        fun seconds(from: Instant, to: Instant) = spans.sumOf {
            val start = maxOf(it.start, from)
            val end = minOf(it.end, to)
            if (end.isAfter(start)) Duration.between(start, end).seconds else 0L
        }
        val first = dayOf(spans.first().start)
        val last = dayOf(spans.last().end)
        return generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.map { date ->
            val from = date.atTime(AppDay.TURNS_AT, 0).atZone(zone).toInstant()
            val late = date.atTime(LATE_FROM, 0).atZone(zone).toInstant()
            val to = date.plusDays(1).atTime(AppDay.TURNS_AT, 0).atZone(zone).toInstant()
            ScreenDay(date, (seconds(from, to) / 60).toInt(), (seconds(late, to) / 60).toInt())
        }.toList()
    }
}
