package com.abusaeed.rytmo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The light button. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(Palette.Mist)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Palette.Navy, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text("  →", color = Palette.Navy, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** Today's headline beside the recovery ring. [fraction] grows with the entrance. */
@Composable
fun HeroCard(
    headline: String,
    advice: String,
    fraction: Float,
    centre: String,
    word: String,
    wordColor: Color,
    onReplay: () -> Unit,
    onWhy: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF025E8E), Palette.Deep02)))
            .border(1.dp, Palette.Edge, RoundedCornerShape(26.dp))
            .padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(headline, fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp)
            Text(advice, color = Palette.Mist, fontSize = 13.sp, lineHeight = 18.sp)
            PillButton(tr("See why", "কেন, দেখুন"), onWhy)
        }
        val label = tr("Recovery", "রিকভারি")
        Box(
            Modifier
                .size(140.dp)
                .semantics { contentDescription = "$label $centre, $word" }
                .clip(CircleShape)
                .clickable(onClick = onReplay),
            contentAlignment = Alignment.Center,
        ) {
            val brand = Palette.Mist
            val track = Palette.Line
            Canvas(Modifier.size(140.dp)) {
                val stroke = 10.dp.toPx()
                val box = Size(size.width - stroke, size.height - stroke)
                val corner = Offset(stroke / 2, stroke / 2)
                drawArc(track, 0f, 360f, false, corner, box, style = Stroke(stroke))
                if (fraction > 0f) {
                    drawArc(brand, -90f, 360f * fraction.coerceIn(0f, 1f), false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            // Sized in dp, so a large system font does not push the number out of the ring.
            val density = LocalDensity.current
            fun fixed(size: Dp): TextUnit = with(density) { size.toSp() }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centre, fontFamily = NumberFont, fontSize = fixed(46.dp), lineHeight = fixed(52.dp))
                Text(label, color = Palette.Mist, fontSize = fixed(11.dp), lineHeight = fixed(15.dp))
                Text(word, color = wordColor, fontSize = fixed(13.dp), lineHeight = fixed(18.dp), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Each shortcut's own colour, deep enough to read on a mist tile. */
private fun tileInk(art: Art) = when (art) {
    Glyph.SLEEP -> Color(0xFF5B45D6)
    Glyph.HEART -> Color(0xFFD92D4C)
    Glyph.ACTIVITY -> Color(0xFFD35F00)
    Glyph.JOURNAL -> Color(0xFF07855A)
    else -> Color(0xFF0277B5)
}

/** Square buttons to the places used most. */
@Composable
fun Shortcuts(items: List<Triple<Art, String, () -> Unit>>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        items.forEach { (art, name, go) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier
                        .size(56.dp, 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Palette.Mist)
                        .semantics { contentDescription = name }
                        .clickable(role = Role.Button, onClick = go),
                    contentAlignment = Alignment.Center,
                ) { ArtIcon(art, tileInk(art), 30.dp) }
                Text(name, color = Palette.Muted, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

/** A small card: a drawing, a name, a number and one line about it. */
@Composable
fun SmallCard(
    title: String,
    value: String,
    sub: String,
    modifier: Modifier,
    onClick: () -> Unit,
    art: @Composable () -> Unit,
) {
    Column(
        modifier.card(RoundedCornerShape(22.dp)).clickable(onClick = onClick).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.Center) { art() }
        Text(title, color = Palette.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, fontFamily = NumberFont, fontSize = 24.sp, maxLines = 1)
        Text(sub, color = Palette.Brand, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The last few nights as bars, the newest one bright. A night with no record is a dot. */
@Composable
fun NightBars(minutes: List<Int?>, grow: Float) {
    val color = Palette.Brand
    Canvas(Modifier.width((minutes.size * 13).dp).height(44.dp)) {
        val top = (minutes.filterNotNull().maxOrNull() ?: 1).coerceAtLeast(1)
        val bar = 7.dp.toPx()
        val gap = 6.dp.toPx()
        minutes.forEachIndexed { i, value ->
            val height = if (value == null) bar else (size.height * value / top * grow).coerceAtLeast(bar)
            drawRoundRect(
                color.copy(alpha = if (value == null) 0.2f else if (i == minutes.lastIndex) 1f else 0.45f),
                Offset(i * (bar + gap), size.height - height),
                Size(bar, height),
                CornerRadius(bar / 2),
            )
        }
    }
}

/** Half a ring, filled by [fraction]. */
@Composable
fun HalfArc(fraction: Float) {
    val color = Palette.Brand
    val track = Palette.Line
    Canvas(Modifier.size(62.dp, 36.dp)) {
        val stroke = 7.dp.toPx()
        val box = Size(size.width - stroke, size.width - stroke)
        val corner = Offset(stroke / 2, stroke / 2)
        drawArc(track, 180f, 180f, false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
        val sweep = 180f * fraction.coerceIn(0f, 1f)
        if (sweep > 0f) drawArc(color, 180f, sweep, false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
