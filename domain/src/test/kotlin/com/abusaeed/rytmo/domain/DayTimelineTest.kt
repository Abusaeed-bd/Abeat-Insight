package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class DayTimelineTest {
    private val date = LocalDate.of(2026, 12, 28)
    private val zone = ZoneOffset.UTC
    private fun at(hour: Int, minute: Int = 0, day: LocalDate = date) = day.atTime(hour, minute).toInstant(zone)

    @Test
    fun keepsTheDayInOrderIncludingASleepThatBeganTheEveningBefore() {
        val sleep = DayEvent(EventKind.SLEEP, at(23, 0, date.minusDays(1)), at(6))
        val water = DayEvent(EventKind.WATER, at(9), value = 250.0)
        val yesterday = DayEvent(EventKind.WATER, at(9, day = date.minusDays(1)))
        val tomorrow = DayEvent(EventKind.FOOD, at(0, day = date.plusDays(1)))
        assertEquals(listOf(sleep, water), DayTimeline.order(date, zone, listOf(water, yesterday, tomorrow, sleep)))
    }

    @Test
    fun aRaisedHeartDuringAWalkIsNotListedTwice() {
        val walk = DayEvent(EventKind.TRIP, at(17), at(17, 40), label = "WALK")
        val during = DayEvent(EventKind.RAISED_HEART, at(17, 5), at(17, 30), 105.0)
        val later = DayEvent(EventKind.RAISED_HEART, at(20), at(20, 15), 98.0)
        assertEquals(listOf(walk, later), DayTimeline.order(date, zone, listOf(later, during, walk)))
    }
}
