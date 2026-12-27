package com.abusaeed.rytmo.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class MinuteWalkTest {
    private fun at(time: String) = Instant.parse("2026-12-26T${time}:00Z")

    @Test
    fun blocksStartAtEvenHours() {
        assertEquals(at("10:00"), MinuteWalk.blockStart(at("11:35")))
        assertEquals(at("12:00"), MinuteWalk.blockStart(at("12:00")))
    }

    @Test
    fun anAnswerIsFollowedFromItsLastMinute() {
        assertEquals(at("11:36"), MinuteWalk.next(at("10:00"), listOf(at("10:00"), at("11:35"))))
    }

    @Test
    fun anEmptyAnswerMovesToTheNextBlock() {
        assertEquals(at("12:00"), MinuteWalk.next(at("11:36"), emptyList()))
        assertEquals(at("12:00"), MinuteWalk.next(at("11:36"), listOf(at("10:00"))))
    }

    @Test
    fun anAnswerThatSkipsAheadIsNotAskedForAgain() {
        assertEquals(at("20:33"), MinuteWalk.next(at("10:00"), listOf(at("20:00"), at("20:32"))))
    }

    @Test
    fun earlierBlocksAreAskedFromWhereTheyWereLeft() {
        val now = at("20:33")
        assertEquals(at("18:00"), MinuteWalk.startOfEarlier(at("18:00"), now))
        val furthest = Instant.parse("2026-12-25T20:00:00Z")
        assertEquals(furthest, MinuteWalk.startOfEarlier(null, now))
        assertEquals(furthest, MinuteWalk.startOfEarlier(Instant.parse("2026-12-20T08:00:00Z"), now))
    }

    @Test
    fun bandStepsSurviveSaving() {
        val day = DayRaw(bandSteps = listOf(Sample(at("10:00"), 42.0, Biokoop.SOURCE)))
        assertEquals(false, day.isEmpty)
        assertEquals(day, RawCodec.decode(RawCodec.encode(day)))
    }
}
