package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendsTest {
    private val today = LocalDate.of(2027, 2, 20)
    private val fast = FastTimes(5 * 60, 18 * 60)

    @Test
    fun theFastRunsFromSehriToIftar() {
        assertTrue(!fast.fasting(4 * 60 + 59))
        assertTrue(fast.fasting(5 * 60))
        assertTrue(!fast.fasting(18 * 60))
        assertEquals(30, fast.minutesToIftar(17 * 60 + 30))
        assertNull(fast.minutesToIftar(20 * 60))
    }

    @Test
    fun drinkingIsCountedFromTheLastIftar() {
        assertEquals(LocalDateTime.of(2027, 2, 19, 18, 0), fast.openedAt(LocalDateTime.of(2027, 2, 20, 4, 0)))
        assertEquals(LocalDateTime.of(2027, 2, 20, 18, 0), fast.openedAt(LocalDateTime.of(2027, 2, 20, 18, 0)))
    }

    @Test
    fun aNightIsSplitAtSehriWithoutCountingOverlapsTwice() {
        fun at(day: LocalDate, hour: Int, minute: Int = 0) = day.atTime(hour, minute).toInstant(ZoneOffset.UTC)
        val spans = listOf(
            Span(at(today.minusDays(1), 23), at(today, 4)),
            Span(at(today, 3), at(today, 4)),
            Span(at(today, 4, 45), at(today, 7)),
        )
        assertEquals(315 to 120, fast.split(spans, today, ZoneOffset.UTC))
    }

    private fun walk(back: Long, heart: Int, metres: Double = 1500.0, seconds: Long = 1200) =
        WalkEffort(today.minusDays(back), metres, seconds, heart)

    @Test
    fun walkingWithALowerHeartRateReadsAsBetter() {
        val walks = listOf(walk(1, 100), walk(3, 100), walk(5, 100), walk(40, 115), walk(45, 115), walk(50, 115))
        val result = WalkTrend.of(today, walks)!!
        assertEquals(0.75, result.now, 0.001)
        assertEquals(1, result.direction)
        assertEquals(3, result.walks)
    }

    @Test
    fun strollsRidesAndTooFewWalksSayNothing() {
        assertNull(WalkTrend.of(today, listOf(walk(1, 100), walk(2, 100))))
        val wrong = listOf(walk(1, 100, seconds = 300), walk(2, 100, metres = 6000.0), walk(3, 100, metres = 300.0))
        assertNull(WalkTrend.of(today, wrong))
    }

    private fun days(recentHeart: Double, recentSleep: Int) = (0L..34L).map {
        DaySummary(today.minusDays(it), sleepHr = if (it < 7) recentHeart else 60.0, asleepMin = if (it < 7) recentSleep else 420)
    }

    @Test
    fun aWeekWithAHigherHeartAndLessSleepIsReported() {
        val found = Drifts.of(today, days(66.0, 340))
        assertEquals(listOf(DriftMeasure.SLEEP_HR, DriftMeasure.SLEEP), found.map { it.measure })
        assertEquals(60.0, found.first().usual, 0.001)
    }

    @Test
    fun smallMovesAndGoodOnesAreLeftAlone() {
        assertTrue(Drifts.of(today, days(61.0, 410)).isEmpty())
        assertTrue(Drifts.of(today, days(54.0, 500)).isEmpty())
        assertTrue(Drifts.of(today, days(70.0, 300).take(10)).isEmpty())
    }

    @Test
    fun aMonthAveragesOnlyItsOwnDaysAndLeavesTodaysStepsOut() {
        val january = (1..10).map { DaySummary(LocalDate.of(2027, 1, it), asleepMin = 400, steps = 5000) }
        val february = (1..20).map { DaySummary(LocalDate.of(2027, 2, it), asleepMin = 360 + it, steps = if (it == 20) 100L else 7000L) }
        val all = january + february
        val month = Months.of(YearMonth.of(2027, 2), all, 480, today)
        assertEquals(20, month.days)
        assertEquals(370.5, month.values.getValue(Measure.ASLEEP)!!, 0.001)
        assertEquals(7000.0, month.values.getValue(Measure.STEPS)!!, 0.001)
        assertEquals(LocalDate.of(2027, 2, 20), month.longestSleep!!.date)
        val before = Months.of(YearMonth.of(2027, 1), all, 480, today)
        assertEquals(5000.0, before.values.getValue(Measure.STEPS)!!, 0.001)
        assertEquals(listOf(YearMonth.of(2027, 2), YearMonth.of(2027, 1)), Months.available(all))
    }
}
