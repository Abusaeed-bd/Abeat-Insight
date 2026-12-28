package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoachQuestionsTest {
    private val zone = ZoneId.of("Asia/Dhaka")

    /** A Sunday. */
    private val today = LocalDate.of(2026, 12, 27)

    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant()

    private fun nights(count: Int, asleep: Int) =
        (0 until count).map { DaySummary(today.minusDays(it.toLong()), asleepMin = asleep) }

    private fun data(days: List<DaySummary> = emptyList(), hour: Int = 8, date: LocalDate = today) =
        CoachData(date, hour * 60, zone, days)

    private fun next(data: CoachData, memory: CoachMemory = CoachMemory()) =
        CoachQuestions.next(data, memory, at(data.today, data.minute / 60))

    /** Leaves out the questions that need no data at all. */
    private val quiet = CoachMemory().switch(CoachTopic.GOAL, false)

    @Test
    fun `without data nothing is said about sleep or body`() {
        assertEquals(CoachQuestion.FIRST_GOAL, next(data()))
        assertNull(next(data(), quiet))
    }

    @Test
    fun `three short nights are noticed in the morning only`() {
        val days = nights(3, 400)
        assertEquals(CoachQuestion.THREE_SHORT_NIGHTS, next(data(days), quiet))
        assertNull(next(data(days, hour = 14), quiet))
        assertNull(next(data(nights(2, 400)), quiet))
    }

    @Test
    fun `a night under five hours brings the warning first`() {
        assertEquals(CoachQuestion.DRIVE_CAREFULLY, next(data(nights(3, 280))))
    }

    @Test
    fun `two a day, but a safety message still comes`() {
        var memory = CoachMemory()
            .shown(CoachQuestion.FIRST_GOAL, today)
            .answered(CoachQuestion.FIRST_GOAL, 0, at(today, 8), today)
        memory = memory.shown(CoachQuestion.THREE_SHORT_NIGHTS, today)
            .answered(CoachQuestion.THREE_SHORT_NIGHTS, 1, at(today, 8), today)
        assertEquals(CoachTopic.SLEEP, memory.focus)
        assertNull(next(data(nights(3, 400)), memory))
        assertEquals(CoachQuestion.DRIVE_CAREFULLY, next(data(nights(3, 280)), memory))
    }

    @Test
    fun `a question stays until answered and does not come back for a week`() {
        val memory = quiet.shown(CoachQuestion.THREE_SHORT_NIGHTS, today)
        assertEquals(CoachQuestion.THREE_SHORT_NIGHTS, next(data(nights(3, 400)), memory))
        val done = memory.answered(CoachQuestion.THREE_SHORT_NIGHTS, 2, at(today, 8), today)
        fun later(days: Long) = today.plusDays(days).let { date ->
            next(data((0L..2L).map { DaySummary(date.minusDays(it), asleepMin = 400) }, date = date), done)
        }
        // The next day it is the follow-up, not the same question.
        assertEquals(CoachQuestion.DID_YOU, later(1))
        assertNull(later(6))
        assertEquals(CoachQuestion.THREE_SHORT_NIGHTS, later(7))
    }

    @Test
    fun `three times without an answer stops it for a month`() {
        val q = CoachQuestion.MUSCLES
        var memory = quiet
        var day = today
        repeat(3) {
            memory = memory.shown(q, day)
            day = day.plusDays(30)
        }
        assertEquals(2, memory.asked.getValue(q).misses)
        // Every seven days would be allowed, but not after the third silence.
        val weekly = CoachQuestion.THREE_SHORT_NIGHTS
        var silent = quiet
        day = today
        repeat(3) {
            silent = silent.shown(weekly, day)
            day = day.plusDays(7)
        }
        fun short(date: LocalDate) = data((0L..2L).map { DaySummary(date.minusDays(it), asleepMin = 400) }, date = date)
        assertNull(next(short(day), silent))
        assertEquals(weekly, next(short(day.plusDays(23)), silent))
    }

    @Test
    fun `only one question about a thing on one day`() {
        val memory = quiet.answered(CoachQuestion.THREE_SHORT_NIGHTS, 0, at(today, 8), today)
        assertNull(next(data(nights(3, 340)), memory))
        assertEquals(CoachQuestion.BAD_NIGHT, next(data(nights(3, 340)), quiet.answered(CoachQuestion.WEIGH_TODAY, 1, at(today, 8), today)
            .shown(CoachQuestion.THREE_SHORT_NIGHTS, today.minusDays(1))))
    }

    @Test
    fun `do not ask again means never`() {
        val memory = quiet.answered(CoachQuestion.WEIGH_TODAY, 2, at(today, 8), today)
        val date = today.plusDays(60)
        val data = data(date = date).copy(weights = listOf(today.minusDays(8) to 70.0))
        assertNull(next(data, memory))
        assertEquals(CoachQuestion.WEIGH_TODAY, next(data, quiet))
    }

    @Test
    fun `later hides it for half an hour`() {
        val heart = (0..100).map { Sample(at(today, 12).minusSeconds(it * 70L), 70.0, "band") }
        val data = data(hour = 12).copy(heart = heart)
        assertEquals(CoachQuestion.SITTING_LONG, next(data, quiet))
        val later = quiet.answered(CoachQuestion.SITTING_LONG, 1, at(today, 12), today)
        assertNull(CoachQuestions.next(data, later, at(today, 12).plusSeconds(60)))
        assertEquals(CoachQuestion.SITTING_LONG, CoachQuestions.next(data, later, at(today, 12).plusSeconds(31 * 60)))
    }

    @Test
    fun `sitting is not claimed without recent readings`() {
        val old = (0..100).map { Sample(at(today, 9).minusSeconds(it * 70L), 70.0, "band") }
        assertNull(next(data(hour = 12).copy(heart = old), quiet))
    }

    @Test
    fun `weight change is measured over about four weeks`() {
        val data = data(hour = 18).copy(weights = listOf(today.minusDays(28) to 70.0, today.minusDays(1) to 72.5))
        assertEquals(CoachQuestion.WEIGHT_UP, next(data, quiet))
    }

    @Test
    fun `what is remembered survives being written down`() {
        val memory = quiet.answered(CoachQuestion.LATE_LAST_NIGHT, 0, at(today, 8), today)
            .switch(CoachTopic.WEIGHT, false)
        assertEquals(memory, CoachMemory.decode(memory.encode()))
        assertEquals(CoachQuestion.LATE_LAST_NIGHT to 0, memory.triedYesterday(today.plusDays(1)))
        assertEquals(CoachMemory(), CoachMemory.decode("nonsense\n|||"))
    }

    @Test
    fun `every answer has its words`() {
        CoachQuestion.entries.forEach {
            assertEquals(it.name, it.actions.size, CoachWords.of(it).answers.size)
        }
        assertEquals(CoachQuestion.entries.size, CoachQuestion.entries.map { it.number }.toSet().size)
    }
}
