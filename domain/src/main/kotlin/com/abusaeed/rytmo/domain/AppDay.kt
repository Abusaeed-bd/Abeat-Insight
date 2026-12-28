package com.abusaeed.rytmo.domain

import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Which day the app is showing. Just after midnight the person has not slept yet, so the day
 * that is ending stays on the screen until [TURNS_AT], unless the new day already has a night.
 */
object AppDay {
    const val TURNS_AT = 4
    const val NIGHT_MIN = 180

    fun of(now: LocalDateTime, days: List<DaySummary>): LocalDate {
        val date = now.toLocalDate()
        if (now.hour >= TURNS_AT) return date
        val slept = days.any { it.date == date && (it.asleepMin ?: 0) >= NIGHT_MIN }
        return if (slept) date else date.minusDays(1)
    }
}
