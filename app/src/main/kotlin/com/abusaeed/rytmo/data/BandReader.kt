package com.abusaeed.rytmo.data

import android.content.Context
import com.abusaeed.rytmo.domain.BandReply
import com.abusaeed.rytmo.domain.Biokoop
import com.abusaeed.rytmo.domain.DayRaw
import com.abusaeed.rytmo.domain.MinuteWalk
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

enum class BandPart { BATTERY, SLEEP, MINUTES, STRESS }

/** Up to when minutes have been asked for, or null before the first time. */
fun Settings.walkedTo(): Instant? = bandWalkedTo.takeIf { it > 0 }?.let(Instant::ofEpochSecond)

/** What is asked of the band, the same whether the app is open or not. */
object BandReader {
    /** Only one read of the band at a time, whoever starts it. */
    val busy = Mutex()

    private const val NIGHTS = 5L

    private const val MINUTE_ROUNDS = 30
    private const val CLOSE_ENOUGH = 5L

    /**
     * Asks for everything. [walkedTo] is what the last read returned, so that only what has not been
     * asked for is asked again. The value returned is to be kept once the readings have been saved.
     */
    suspend fun ask(
        link: BandLink,
        walkedTo: Instant?,
        note: (String) -> Unit = {},
        answered: (BandPart, LocalDate, Boolean) -> Unit,
    ): Instant {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        fun start(date: LocalDate) = date.atStartOfDay(zone).toInstant()
        fun end(date: LocalDate) = start(date.plusDays(1)).minusSeconds(1)

        suspend fun part(part: BandPart, query: Biokoop.Query, from: LocalDate, to: LocalDate) {
            answered(part, to, link.read(query, start(from), end(to)) != null)
        }
        part(BandPart.BATTERY, Biokoop.Query.BATTERY, today, today)
        part(BandPart.SLEEP, Biokoop.Query.SLEEP, today.minusDays(NIGHTS), today)

        // The two hours that are running come first: they matter most.
        val now = Instant.now()
        val running = MinuteWalk.blockStart(now)
        val justNow = maxOf(now.minus(Duration.ofMinutes(CLOSE_ENOUGH)), running.plusSeconds(1))
        walk(link, running, justNow, note) {
            answered(BandPart.MINUTES, today, it)
        }
        // Then what was counted in earlier blocks after they were last read.
        val reached = walk(link, MinuteWalk.startOfEarlier(walkedTo, now), running, note)

        part(BandPart.STRESS, Biokoop.Query.STRESS, today.minusDays(1), today.minusDays(1))
        part(BandPart.STRESS, Biokoop.Query.STRESS, today, today)
        return minOf(reached, running)
    }

    /**
     * Asks for the minutes from [from] until [until], one answer after another, each to the end of
     * its day as Kstyle does. Returns how far it got.
     */
    private suspend fun walk(
        link: BandLink,
        from: Instant,
        until: Instant,
        note: (String) -> Unit,
        first: (Boolean) -> Unit = {},
    ): Instant {
        val zone = ZoneId.systemDefault()
        val clock = DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(zone)
        var after = from
        // Only what was answered counts as done; the rest is asked again next time.
        var reached = from
        for (round in 1..MINUTE_ROUNDS) {
            if (after >= until) break
            val dayEnd = after.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().minusSeconds(1)
            note("asking minutes from ${clock.format(after)}")
            val reply = link.read(Biokoop.Query.MINUTES, after, dayEnd) as? BandReply.Minutes
            if (round == 1) first(reply != null)
            if (reply == null) {
                if (link.step != LinkStep.READY) break
                after = MinuteWalk.next(after, emptyList())
                continue
            }
            after = MinuteWalk.next(after, reply.minutes.map { it.time })
            reached = after
        }
        return reached
    }

    /** The oldest night asked for may be cut off at its start, so it is not kept. */
    fun trim(found: DayRaw): DayRaw {
        val zone = ZoneId.systemDefault()
        val oldest = LocalDate.now(zone).minusDays(NIGHTS)
        return found.copy(sleep = found.sleep.filter { it.end.atZone(zone).toLocalDate().isAfter(oldest) })
    }

    /** A read with no screen: connect, ask, save, disconnect. False if the band was not reached. */
    suspend fun readAndSave(context: Context): Boolean = withContext(Dispatchers.Main) {
        val settings = Settings(context)
        val link = BandLink(context)
        val address = settings.bandAddress
        if (address.isEmpty() || !link.bluetoothOn() || !busy.tryLock()) return@withContext false
        var found = DayRaw()
        link.onReply = { found = found.plus(Biokoop.readings(it)) }
        try {
            if (!link.connect(address)) return@withContext false
            val walked = ask(link, settings.walkedTo()) { _, _, _ -> }
            val kept = trim(found)
            if (!kept.isEmpty) {
                val dao = RytmoDatabase.get(context).days()
                Repository(HealthSource(context), dao, settings).saveBand(kept)
            }
            settings.bandWalkedTo = walked.epochSecond
            true
        } finally {
            link.close()
            busy.unlock()
        }
    }
}
