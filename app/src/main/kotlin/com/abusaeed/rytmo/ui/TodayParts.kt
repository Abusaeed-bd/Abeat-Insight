package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.domain.Compare
import com.abusaeed.rytmo.domain.DaySummary
import com.abusaeed.rytmo.domain.Measure
import com.abusaeed.rytmo.domain.Recovery
import com.abusaeed.rytmo.domain.Week
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** The filled button. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = 46.dp)
            .clip(CircleShape)
            .background(Palette.Brand)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Palette.OnBrand, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Recovery on the dial: its colour, its word and the needle all say how the day stands. */
@Composable
fun RecoveryDial(recovery: Recovery, grow: Float, modifier: Modifier = Modifier) {
    val (word, color) = recoveryWord(recovery)
    val label = tr("Recovery", "রিকভারি")
    val (share, centre) = when (recovery) {
        is Recovery.Ready -> recovery.score / 100f to "${(recovery.score * grow).roundToInt()}"
        is Recovery.Calibrating -> recovery.nights / recovery.required.toFloat() to "${recovery.nights}/${recovery.required}"
        is Recovery.Missing -> 0f to "—"
    }
    val ready = recovery is Recovery.Ready
    TickDial(236.dp, share * grow, color, "$label $centre, $word", modifier, numbers = ready, needle = ready) {
        Text(centre, fontFamily = NumberFont, fontSize = fixed(if (ready) 74.dp else 56.dp), lineHeight = fixed(78.dp), maxLines = 1)
        Text(word, color = color, fontSize = fixed(17.dp), lineHeight = fixed(22.dp), fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Recovery of the last seven days under the dial. Nothing is drawn before there are two. */
@Composable
fun RecoveryWave(recovery: Recovery, date: LocalDate, days: List<DaySummary>, needMin: Int, grow: Float, modifier: Modifier = Modifier) {
    val week = remember(days, date, needMin) { Compare.daily(date, days, Measure.RECOVERY, Week.DAYS, needMin) }
    if (week.count { it.second != null } < 2) return
    val language = LocalConfiguration.current.locales[0].language
    val locale = if (language == "bn") Locale("bn") else Locale.ENGLISH
    val today = tr("Today", "আজ")
    val names = week.map { (day, _) -> if (day == date) today else day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) }
    val said = week.mapIndexed { i, (_, value) -> "${names[i]} ${value?.roundToInt() ?: "—"}" }.joinToString()
    Wave(week.map { it.second }, names, recoveryWord(recovery).second, grow, tr("Recovery, last 7 days: ", "রিকভারি, শেষ ৭ দিন: ") + said, modifier)
}

/** A ring with its number and name inside and one line under it. */
@Composable
fun SmallDial(
    title: String,
    value: String,
    sub: String,
    share: Float,
    modifier: Modifier,
    goal: ClosedFloatingPointRange<Float>? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier.clip(CardShape).clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GoalRing(94.dp, share, goal) {
            Text(value, fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = fixed(24.dp), lineHeight = fixed(27.dp), maxLines = 1)
            Text(title, color = Palette.Muted, fontSize = fixed(14.dp), lineHeight = fixed(17.dp), maxLines = 1)
        }
        Text(sub, color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The newest reading of something, with its own line through today. */
@Composable
fun ReadingRow(title: String, sub: String, value: String, unit: String, line: List<Double?>, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(104.dp)) {
            Text(title, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = Palette.Muted, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MiniLine(line, color, Modifier.weight(1f).height(32.dp))
        Row(Modifier.width(84.dp), horizontalArrangement = Arrangement.End) {
            Text(value, Modifier.alignByBaseline(), fontFamily = NumberFont, fontSize = fixed(25.dp), maxLines = 1)
            if (unit.isNotEmpty()) Text(" $unit", Modifier.alignByBaseline(), color = Palette.Muted, fontSize = fixed(14.dp), maxLines = 1)
        }
    }
}

/** One thing over the last seven days: its average, its shape and what to hold it against. */
@Composable
fun WeekCard(
    title: String,
    value: String,
    sub: String,
    modifier: Modifier,
    unit: String = "",
    subColor: Color = Palette.Muted,
    onClick: () -> Unit,
    art: @Composable (Modifier) -> Unit,
) {
    Column(modifier.card().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp)) {
        Text(title, color = Palette.Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row {
            Text(value, Modifier.alignByBaseline(), fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = fixed(23.dp), maxLines = 1, softWrap = false)
            // Written even when empty, so that every card is equally tall.
            Text(" $unit", Modifier.alignByBaseline(), color = Palette.Muted, fontSize = fixed(12.dp), maxLines = 1, softWrap = false)
        }
        art(Modifier.fillMaxWidth().padding(vertical = 5.dp).height(30.dp))
        Text(sub, color = subColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
