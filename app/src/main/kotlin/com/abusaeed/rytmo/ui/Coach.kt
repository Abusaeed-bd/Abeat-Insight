package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.domain.Recovery
import androidx.compose.runtime.Composable
import com.abusaeed.rytmo.domain.Advice
import com.abusaeed.rytmo.domain.AdviceKind
import com.abusaeed.rytmo.domain.Bedtime
import com.abusaeed.rytmo.domain.Coach
import com.abusaeed.rytmo.domain.Metric
import java.time.LocalDate
import java.time.LocalTime

/**
 * The one thing worth saying under Today's headline: a safety warning if there is one, otherwise
 * bedtime or a habit. Whether to take it easy is already in the headline, so it is not said twice.
 */
@Composable
fun todaysAdvice(state: HomeState, profile: Profile, notes: Notes, recovery: Recovery): String {
    val today = LocalDay.current
    val all = Coach.advise(today, state.days, profile.sleepNeedMin, notes.journal, notes.ratings)
    val advice = all.firstOrNull { it.kind.safety }
        ?: all.firstOrNull { it.kind == AdviceKind.EARLIER_BED }
        ?: all.firstOrNull { it.kind == AdviceKind.HABIT }
    if (advice != null) {
        return when {
            advice.kind != AdviceKind.EARLIER_BED -> adviceText(advice, "")
            else -> {
                val bed = tonightBed(state, profile)
                val now = LocalTime.now()
                val at = clock(bed.at)
                when {
                    today != LocalDate.now() && Bedtime.isPast(now.hour * 60 + now.minute, bed.at) ->
                        tr("It is late now. Try to get to sleep soon.", "অনেক রাত হয়ে গেছে। এখন ঘুমিয়ে পড়ার চেষ্টা করুন।")
                    bed.isStep -> tr("Try to be in bed by $at, a little earlier than usual.", "আজ $at-এর মধ্যে শুয়ে পড়ুন, অন্য দিনের চেয়ে একটু আগে।")
                    else -> tr("Try to be in bed by $at tonight.", "আজ $at-এর মধ্যে বিছানায় যাওয়ার চেষ্টা করুন।")
                }
            }
        }
    }
    return when (recovery) {
        is Recovery.Ready -> tr("Out of 100, from last night’s sleep and heart.", "১০০-র মধ্যে, গত রাতের ঘুম আর হার্ট থেকে।")
        is Recovery.Calibrating -> {
            val left = recovery.required - recovery.nights
            tr("Your score appears after $left more nights with the band.", "আর $left রাত ব্যান্ড পরে ঘুমালে স্কোর আসবে।")
        }
        is Recovery.Missing -> tr("Open Kstyle so the band sends last night.", "Kstyle খুলুন, তাহলে ব্যান্ড গত রাতের ডেটা পাঠাবে।")
    }
}

@Composable
private fun adviceText(advice: Advice, bed: String): String = when (advice.kind) {
    AdviceKind.KEEPS_OFF -> tr(
        "Your night signals have been outside your usual for 3 days. Rest, and if you feel unwell or it continues, see a doctor.",
        "৩ দিন ধরে রাতের সংকেত আপনার স্বাভাবিকের বাইরে। বিশ্রাম নিন, খারাপ লাগলে বা এমন চলতে থাকলে ডাক্তার দেখান।",
    )
    AdviceKind.SIGNALS_OFF -> tr(
        "Heart rate was up and HRV down last night. This can happen after poor sleep, a late meal, stress or illness. Take it easy.",
        "গত রাতে হার্ট রেট বেশি আর HRV কম ছিল। কম ঘুম, রাতে দেরিতে খাওয়া, চাপ বা অসুস্থতায় এমন হতে পারে। আজ হালকা থাকুন।",
    )
    AdviceKind.REST_DAY -> tr("Recovery is low. Keep today light: walk, drink water, skip hard exercise.", "রিকভারি কম। আজ হালকা থাকুন: হাঁটুন, পানি খান, ভারী ব্যায়াম বাদ দিন।")
    AdviceKind.EASY_DAY -> tr("Recovery is fair. A moderate day suits you.", "রিকভারি মাঝারি। আজ মাঝারি পরিশ্রম ঠিক আছে।")
    AdviceKind.PUSH_DAY -> tr("Recovery is good. A good day for harder exercise if you want it.", "রিকভারি ভালো। চাইলে আজ ভারী ব্যায়াম করতে পারেন।")
    AdviceKind.EARLIER_BED -> tr(
        "You are short of sleep. Try being in bed by $bed tonight. The Sleep tab shows how that is worked out.",
        "আপনার ঘুম কম হচ্ছে। আজ $bed-এর মধ্যে বিছানায় যান। হিসাবটা ঘুম ট্যাবে দেখা যাবে।",
    )
    AdviceKind.HABIT -> {
        val effect = advice.effect!!
        val habit = habitName(effect.tag)
        val what = when (effect.metric) {
            Metric.HRV -> tr("your HRV was lower", "আপনার HRV কম ছিল")
            Metric.SLEEP_HR -> tr("your sleeping heart rate was higher", "আপনার ঘুমের হার্ট রেট বেশি ছিল")
            Metric.ASLEEP -> tr("you slept less", "ঘুম কম হয়েছে")
        }
        tr("After days with “$habit”, $what. Try a week without it and compare.", "“$habit” থাকা দিনের পর $what। এক সপ্তাহ বাদ দিয়ে মিলিয়ে দেখুন।")
    }
    AdviceKind.WEAR_AT_NIGHT -> tr("Wear the band tonight and open Kstyle in the morning, so last night’s data arrives.", "আজ রাতে ব্যান্ড পরে ঘুমান আর সকালে Kstyle খুলুন, তাহলে রাতের ডেটা আসবে।")
}
