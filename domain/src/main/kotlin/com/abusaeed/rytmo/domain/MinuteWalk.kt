package com.abusaeed.rytmo.domain

import java.time.Duration
import java.time.Instant

/**
 * One answer of the band holds only the minutes of about two hours, so whatever it counted after the
 * last read of such a block has to be asked for again, from a time inside that block.
 */
object MinuteWalk {
    private const val BLOCK_SECONDS = 7_200L

    /** How far back to ask when nothing has been walked yet, or the last walk is long ago. */
    private val FURTHEST: Duration = Duration.ofHours(24)

    /** The start of the two hours that [time] falls in. */
    fun blockStart(time: Instant): Instant =
        Instant.ofEpochSecond(Math.floorDiv(time.epochSecond, BLOCK_SECONDS) * BLOCK_SECONDS)

    /** Where to begin filling in earlier blocks. Nothing before [walkedTo] needs asking again. */
    fun startOfEarlier(walkedTo: Instant?, now: Instant): Instant {
        val furthest = blockStart(now.minus(FURTHEST))
        return if (walkedTo == null || walkedTo < furthest) furthest else walkedTo
    }

    /**
     * Where to ask next after asking from [from] and getting minutes at [times]. An answer that skips
     * the block asked for says nothing about the blocks in between, so the next one is tried.
     */
    fun next(from: Instant, times: List<Instant>): Instant {
        val end = blockStart(from).plusSeconds(BLOCK_SECONDS)
        val asked = times.any { it >= from && it < end }
        return if (asked) times.max().plusSeconds(60) else end
    }
}
