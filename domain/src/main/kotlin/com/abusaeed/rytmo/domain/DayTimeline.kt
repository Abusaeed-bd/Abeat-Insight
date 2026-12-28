package com.abusaeed.rytmo.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class EventKind { SLEEP, TRIP, EXERCISE, RAISED_HEART, WATER, FOOD, WEIGHT, FEEL }

/** One thing that happened. [end] is null for something noted at a single moment. */
data class DayEvent(
    val kind: EventKind,
    val start: Instant,
    val end: Instant? = null,
    val value: Double? = null,
    /** The kind of trip. */
    val label: String = "",
)

object DayTimeline {
    /**
     * What touched [date], earliest first. A raised heart rate during a recorded walk, ride or
     * exercise is already explained by it, so it is not listed a second time.
     */
    fun order(date: LocalDate, zone: ZoneId, events: List<DayEvent>): List<DayEvent> {
        val from = date.atStartOfDay(zone).toInstant()
        val until = date.plusDays(1).atStartOfDay(zone).toInstant()
        val today = events.filter {
            val end = it.end ?: it.start
            it.start.isBefore(until) && !end.isBefore(from)
        }
        val moving = today.filter { it.kind == EventKind.TRIP || it.kind == EventKind.EXERCISE }
        return today.filterNot { raised ->
            raised.kind == EventKind.RAISED_HEART && moving.any { overlaps(it, raised) }
        }.sortedBy { it.start }
    }

    private fun overlaps(a: DayEvent, b: DayEvent) =
        a.start.isBefore(b.end ?: b.start) && b.start.isBefore(a.end ?: a.start)
}
