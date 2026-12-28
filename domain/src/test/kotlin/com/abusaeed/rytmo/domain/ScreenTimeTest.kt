package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTimeTest {
    private val day = LocalDate.of(2027, 1, 10)
    private fun at(date: LocalDate, hour: Int, minute: Int = 0) = date.atTime(hour, minute).toInstant(ZoneOffset.UTC)
    private fun on(date: LocalDate, hour: Int, minute: Int = 0) = ScreenChange(at(date, hour, minute), true)
    private fun off(date: LocalDate, hour: Int, minute: Int = 0) = ScreenChange(at(date, hour, minute), false)

    @Test
    fun useAfterMidnightBelongsToTheEveningBeforeAndCountsAsLate() {
        val days = ScreenTime.days(
            listOf(on(day, 10), off(day, 11), on(day, 22, 30), off(day, 23, 30), on(day.plusDays(1), 0), off(day.plusDays(1), 0, 20)),
            ZoneOffset.UTC, at(day.plusDays(1), 3),
        )
        assertEquals(listOf(ScreenDay(day, 140, 50)), days)
    }

    @Test
    fun aScreenStillOnCountsUpToNowAndAStrayOffIsIgnored() {
        val days = ScreenTime.days(listOf(off(day, 8), on(day, 9), on(day, 9, 30)), ZoneOffset.UTC, at(day, 10))
        assertEquals(listOf(ScreenDay(day, 60, 0)), days)
    }

    @Test
    fun heartRateValuesInBothWidths() {
        assertEquals(HeartRateProfile.Reading(72, null), HeartRateProfile.parse(byteArrayOf(0x00, 72)))
        assertEquals(HeartRateProfile.Reading(200, true), HeartRateProfile.parse(byteArrayOf(0x06, 200.toByte())))
        assertEquals(HeartRateProfile.Reading(300, false), HeartRateProfile.parse(byteArrayOf(0x05, 44, 1)))
        assertNull(HeartRateProfile.parse(byteArrayOf(0x01, 44)))
        assertNull(HeartRateProfile.parse(byteArrayOf(0x00, 0)))
    }

    private val quiet = CoachData(
        today = day.plusDays(1), minute = 8 * 60, zone = ZoneOffset.UTC, days = emptyList(),
        needMin = 480, stepGoal = 8000,
    )

    @Test
    fun theCoachAsksAboutYesterdaysScreenOnlyWhenItWasMuchOrLate() {
        fun ask(used: ScreenDay, minute: Int) = CoachQuestions.next(
            quiet.copy(minute = minute, screen = listOf(used)), CoachMemory(), at(day.plusDays(1), minute / 60),
        )
        assertEquals(CoachQuestion.SCREEN_AT_NIGHT, ask(ScreenDay(day, 200, 90), 8 * 60))
        assertEquals(CoachQuestion.SCREEN_A_LOT, ask(ScreenDay(day, 400, 0), 14 * 60))
        assertTrue(ask(ScreenDay(day, 200, 10), 14 * 60)?.topic != CoachTopic.SCREEN)
    }
}
