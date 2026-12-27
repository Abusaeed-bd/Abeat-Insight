package com.abusaeed.rytmo.domain

import java.time.Duration
import java.time.Instant

/**
 * One answer of the band holds at most 60 minutes of records, starting from the time asked for, so
 * a stretch is read one answer after another. An answer may begin much later than asked when the
 * band has nothing in between, for example while it was off the wrist.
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
     * Where to ask next after asking from [from] and getting minutes at [times]: after the last one.
     * Where nothing from [from] onwards came, the next block is tried.
     */
    fun next(from: Instant, times: List<Instant>): Instant {
        val last = times.filter { it >= from }.maxOrNull()
        return last?.plusSeconds(60) ?: blockStart(from).plusSeconds(BLOCK_SECONDS)
    }
}
