package com.abusaeed.rytmo.ui

import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("EEE · d MMM", Locale.ENGLISH)

@Composable
fun Greeting(name: String, onProfile: () -> Unit) {
    val hour = LocalTime.now().hour
    val hello = when (hour) {
        in 5..11 -> tr("Good morning,", "সুপ্রভাত,")
        in 12..16 -> tr("Good afternoon,", "শুভ অপরাহ্ন,")
        else -> tr("Good evening,", "শুভ সন্ধ্যা,")
    }
    val face = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name, 54, Modifier.clip(face).border(1.dp, Palette.Edge, face).clickable(onClick = onProfile), face)
        Column(Modifier.weight(1f)) {
            Text("$hello ${DAY.format(LocalDay.current)}", color = Palette.Muted, fontSize = 13.sp)
            Text(
                name.ifBlank { "Abeat" },
                fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 32.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A heartbeat line with a gap that keeps travelling along it. */
@Composable
fun PulseLine(color: Color, modifier: Modifier, period: Int = 2400) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val phase by transition.animateFloat(
        200f, 0f, infiniteRepeatable(tween(period, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    val path = remember { PathParser().parsePathString("M2 18h38l8-12 12 24 10-18 7 6h53").toPath() }
    Canvas(modifier) {
        scale(size.width / 132f, size.height / 34f, Offset.Zero) {
            drawPath(
                path, color,
                style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(150f, 50f), phase)),
            )
        }
    }
}

/** Slides up into place; [index] delays each one a little more than the last. */
@Composable
fun Rise(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var shown by rememberSaveable { mutableIntStateOf(0) }
    val progress = remember { Animatable(if (shown == 1) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(600, delayMillis = index * 70, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
        shown = 1
    }
    Box(
        modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 22.dp.toPx()
        },
    ) { content() }
}

/**
 * One number with its icon. [fraction] draws a bar under it, already multiplied by the
 * entrance progress; [extra] replaces the bar.
 */
@Composable
fun MetricCard(
    title: String,
    value: String,
    unit: String,
    sub: String,
    color: Color,
    modifier: Modifier,
    fraction: Float? = null,
    onClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier
            .card()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = Palette.Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
            icon()
        }
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(value, fontFamily = NumberFont, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, maxLines = 1)
            if (unit.isNotEmpty()) Text(" $unit", Modifier.padding(bottom = 8.dp), fontSize = 14.sp, color = Palette.Muted)
        }
        Text(sub, color = Palette.Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        // The same height either way, so two cards side by side line up.
        Box(Modifier.fillMaxWidth().height(18.dp), contentAlignment = Alignment.Center) {
            if (extra != null) {
                extra()
            } else {
                val bar = RoundedCornerShape(3.dp)
                Box(Modifier.fillMaxWidth().height(6.dp).clip(bar).background(Palette.Line)) {
                    if (fraction != null) Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color))
                }
            }
        }
    }
}

private fun Tab.glyph() = when (this) {
    Tab.TODAY -> Glyph.TODAY
    Tab.SLEEP -> Glyph.SLEEP
    Tab.BODY -> Glyph.BODY
    Tab.ACTIVITY -> Glyph.ACTIVITY
    Tab.INSIGHTS -> Glyph.INSIGHTS
}

private fun Tab.colour() = when (this) {
    Tab.TODAY -> Palette.Move
    Tab.SLEEP -> Color(0xFFC9BEFF)
    Tab.BODY -> Palette.Heart
    Tab.ACTIVITY -> Palette.MoveDeep
    Tab.INSIGHTS -> Palette.Oxygen
}

/** The bar sits below the page; each tab keeps its own colour and a dot marks the chosen one. */
@Composable
fun FloatingBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Palette.BgEnd).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            val content = if (on) Palette.Ink else Palette.NavInk
            val dot by animateColorAsState(if (on) tab.colour() else Color.Transparent, label = "dot")
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).selectable(selected = on, role = Role.Tab) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                ArtIcon(tab.glyph(), if (on) tab.colour() else lerp(tab.colour(), Palette.BgEnd, 0.18f), 27.dp, play = if (on) Play.LOOP else Play.STILL)
                Text(
                    tr(tab.en, tab.bn), color = content, fontSize = 11.5.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
            }
        }
    }
}
