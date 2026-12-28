package com.abusaeed.rytmo.ui

import androidx.compose.runtime.compositionLocalOf
import com.abusaeed.rytmo.domain.AppDay
import com.abusaeed.rytmo.domain.DaySummary
import java.time.LocalDate
import java.time.LocalDateTime

/** The day on screen; see [AppDay]. */
fun shownDay(days: List<DaySummary>): LocalDate = AppDay.of(LocalDateTime.now(), days)

val LocalDay = compositionLocalOf<LocalDate> { LocalDate.now() }
