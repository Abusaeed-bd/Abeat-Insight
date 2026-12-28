package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AppDayTest {
    private val date = LocalDate.of(2026, 12, 28)
    private val before = date.minusDays(1)
    private fun at(hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 12, 28, hour, minute)

    @Test
    fun justAfterMidnightTheDayThatIsEndingStays() {
        assertEquals(before, AppDay.of(at(0, 13), emptyList()))
        assertEquals(before, AppDay.of(at(3, 59), emptyList()))
    }

    @Test
    fun theNewDayBeginsAtFour() {
        assertEquals(date, AppDay.of(at(4), emptyList()))
        assertEquals(date, AppDay.of(at(23, 59), emptyList()))
    }

    @Test
    fun aFinishedNightTurnsTheDayEarlyButAShortDozeDoesNot() {
        assertEquals(date, AppDay.of(at(3), listOf(DaySummary(date, asleepMin = 300))))
        assertEquals(before, AppDay.of(at(3), listOf(DaySummary(date, asleepMin = 60))))
        assertEquals(before, AppDay.of(at(3), listOf(DaySummary(before, asleepMin = 420))))
    }
}
