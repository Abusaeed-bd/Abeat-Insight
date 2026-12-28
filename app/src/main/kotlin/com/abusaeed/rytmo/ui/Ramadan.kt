package com.abusaeed.rytmo.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.FastTimes
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The time now, moving on by itself while the screen is open. */
@Composable
fun rememberNow(): LocalDateTime {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            delay(20_000)
            value = LocalDateTime.now()
        }
    }
    return now
}

private fun LocalDateTime.minute() = hour * 60 + minute

/** Today's card while Ramadan mode is on. */
@Composable
fun RamadanCard(fast: FastTimes, notes: Notes, viewModel: HomeViewModel) {
    val now = rememberNow()
    val left = fast.minutesToIftar(now.minute())
    val since = fast.openedAt(now).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val water = notes.logs.filter { it.type == "water" && it.time >= since }.sumOf { it.value }.roundToInt()
    TintCard(Palette.Energy) {
        CardHead(tr("Ramadan", "রমজান"), Glyph.SLEEP, Palette.Energy) {
            if (left != null) Text(tr("${hm(left)} to iftar", "ইফতার ${hm(left)} পরে"), color = Palette.Energy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        if (left != null) {
            Text(
                tr("Fasting. Keep hard work and exercise for after iftar.", "রোজা চলছে। ভারী কাজ বা ব্যায়াম ইফতারের পরে রাখুন।"),
                fontSize = 15.sp, lineHeight = 22.sp,
            )
            Muted(tr("A nap of 20–30 minutes in the day can make up some sleep.", "দিনে ২০–৩০ মিনিট ঘুমিয়ে নিলে ঘুমের ঘাটতি কিছুটা পোষায়।"))
        } else {
            Text(
                tr("Water since iftar: $water ml", "ইফতারের পর থেকে পানি: $water ml"),
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            )
            Muted(tr("A little at a time until sehri is easier than a lot at once.", "সেহরি পর্যন্ত অল্প অল্প করে খান, একবারে অনেক নয়।"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.addLog("water", 250.0) }) { Text("+250 ml") }
                OutlinedButton(onClick = { viewModel.addLog("water", 500.0) }) { Text("+500 ml") }
            }
        }
        Muted(
            tr(
                "Sehri ends ${clock(fast.sehriEnds)}, iftar ${clock(fast.iftar)}. With diabetes, another illness or regular medicine, ask a doctor about fasting.",
                "সেহরি শেষ ${clock(fast.sehriEnds)}, ইফতার ${clock(fast.iftar)}। ডায়াবেটিস, অন্য রোগ বা নিয়মিত ওষুধ থাকলে রোজা নিয়ে ডাক্তারের পরামর্শ নিন।",
            ),
        )
    }
}

/** The switch and the two times, in Settings. */
@Composable
fun RamadanChoices(viewModel: HomeViewModel) {
    val prefs = LocalPrefs.current
    val context = LocalContext.current
    val fast = prefs.fast

    fun pick(minute: Int, save: (Int) -> Unit) {
        TimePickerDialog(context, { _, hour, min -> save(hour * 60 + min) }, minute / 60, minute % 60, false).show()
    }

    Column(Modifier.fillMaxWidth().card()) {
        SwitchRow(
            tr("Ramadan mode", "রমজান মোড"), fast != null,
            { on -> viewModel.setRamadan(on) },
            sub = tr("Changes advice, water counting and coach questions", "পরামর্শ, পানির হিসাব আর কোচের প্রশ্ন বদলায়"),
            icon = Glyph.SLEEP, tint = Palette.Energy,
        )
        if (fast != null) {
            Divide()
            SettingRow(
                tr("Sehri ends", "সেহরির শেষ সময়"), sub = clock(fast.sehriEnds),
                onClick = { pick(fast.sehriEnds) { viewModel.savePrefs(prefs.copy(fast = fast.copy(sehriEnds = it))) } },
            )
            Divide()
            SettingRow(
                tr("Iftar", "ইফতার"), sub = clock(fast.iftar),
                onClick = { pick(fast.iftar) { viewModel.savePrefs(prefs.copy(fast = fast.copy(iftar = it))) } },
            )
        }
    }
    Muted(
        tr(
            "Set the times from your local timetable, and change them as the month goes on. The app does not work them out.",
            "আপনার এলাকার সময়সূচি দেখে সময় দিন, মাস যেমন এগোবে বদলে নেবেন। অ্যাপ নিজে সময় হিসাব করে না।",
        ),
    )
}
