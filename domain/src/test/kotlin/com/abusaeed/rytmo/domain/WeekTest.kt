package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeekTest {
    private val zone = ZoneId.of("Asia/Dhaka")
    private val today = LocalDate.of(2026, 3, 20)

    private fun day(back: Long, steps: Long? = null, sleep: Int? = null, bed: LocalTime? = null): DaySummary {
        val date = today.minusDays(back)
        // A bedtime in the evening belongs to the day before the one the night is counted on.
        val bedDate = if (bed != null && bed.hour >= 12) date.minusDays(1) else date
        return DaySummary(date, asleepMin = sleep, steps = steps, bedTime = bed?.let { bedDate.atTime(it).atZone(zone).toInstant() })
    }

    @Test
    fun `today's unfinished steps are left out and missing days are not zero`() {
        val days = listOf(day(0, steps = 10), day(1, steps = 8000), day(2, steps = 6000), day(4, steps = 7000), day(5, steps = 9000))
        val week = Week.figure(today, days, Measure.STEPS, 480)
        assertEquals(7500.0, week.average!!, 0.001)
        assertEquals(listOf(null, null, 9000.0, 7000.0, null, 6000.0, 8000.0), week.days)
        assertNull(week.usual)
    }

    @Test
    fun `usual is the four weeks before and not the week itself`() {
        val days = (0L..6L).map { day(it, sleep = 400) } + (7L..34L).map { day(it, sleep = 460) } + day(35, sleep = 100)
        val week = Week.figure(today, days, Measure.ASLEEP, 480)
        assertEquals(400.0, week.average!!, 0.001)
        assertEquals(460.0, week.usual!!, 0.001)
    }

    @Test
    fun `three days are too few for an average`() {
        assertNull(Week.figure(today, (0L..2L).map { day(it, sleep = 400) }, Measure.ASLEEP, 480).average)
    }

    @Test
    fun `bedtimes either side of midnight lie next to each other`() {
        val days = listOf(
            day(0, sleep = 400, bed = LocalTime.of(1, 0)),
            day(1, sleep = 400, bed = LocalTime.of(23, 0)),
            day(2, sleep = 400, bed = LocalTime.of(0, 30)),
            day(3, sleep = 400, bed = LocalTime.of(23, 30)),
            // A nap at noon is not a bedtime.
            day(4, sleep = 60, bed = LocalTime.of(12, 0)),
        )
        val bed = Week.bedtimes(today, days, zone)
        assertEquals(0, bed.average)
        assertEquals(120, bed.spread)
        assertEquals(listOf(null, null, null, -30, 30, -60, 60), bed.days)
    }

    @Test
    fun `pieces average what they hold and stay empty where nothing was read`() {
        val from = today.atStartOfDay(zone).toInstant()
        val at = { minute: Long, value: Double -> from.plusSeconds(minute * 60) to value }
        val pieces = Week.pieces(listOf(at(0, 60.0), at(10, 80.0), at(100, 90.0), at(120, 100.0)), from, from.plusSeconds(7200), 4)
        assertEquals(listOf(70.0, null, null, 95.0), pieces)
        assertEquals(emptyList<Double?>(), Week.pieces(emptyList(), from, from, 4))
    }

    @Test
    fun `groups keep every value once`() {
        assertEquals(listOf(1.5, 3.0, null), Week.groups(listOf(1.0, 2.0, 3.0, null, null, null), 3))
        assertEquals(listOf(1.0, null), Week.groups(listOf(1.0, null), 5))
    }
}
