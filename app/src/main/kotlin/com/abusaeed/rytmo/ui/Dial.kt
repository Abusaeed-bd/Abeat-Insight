package com.abusaeed.rytmo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** The space kept free at both sides of every page. */
val PAGE_EDGE = 16.dp

/** Lets a drawing run to both edges of the screen, past the page's side space. */
fun Modifier.bleed(edge: Dp = PAGE_EDGE): Modifier = layout { measurable, constraints ->
    val extra = edge.roundToPx() * 2
    val wide = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

/** A size that does not follow the phone's text size, for numbers that must stay inside a drawing. */
@Composable
fun fixed(size: Dp): TextUnit = with(LocalDensity.current) { size.toSp() }

/**
 * A watch dial of a hundred fine marks. Those up to [share] are lit in [color]; [numbers] writes
 * 0 to 100 along it and [needle] points at the place reached.
 */
@Composable
fun TickDial(
    diameter: Dp,
    share: Float,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    numbers: Boolean = false,
    needle: Boolean = false,
    centre: @Composable ColumnScope.() -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val unlit = Palette.Unlit
    val accent = Palette.Brand
    val label = TextStyle(color = Palette.Muted, fontFamily = NumberFont, fontSize = fixed(12.dp))
    Box(modifier.size(diameter, diameter * 0.88f).semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.width / 2
            // Angles run from lower left (-135) over the top to lower right (135).
            fun at(angle: Float, radius: Float): Offset {
                val a = Math.toRadians(angle.toDouble())
                return Offset(r + radius * sin(a).toFloat(), r - radius * cos(a).toFloat())
            }
            val outer = r - 3.dp.toPx()
            for (i in 0..100) {
                val angle = -135f + i * 2.7f
                val long = i % 10 == 0
                val inner = outer - size.width * if (long) 0.075f else 0.05f
                drawLine(
                    if (i <= share * 100f && share > 0f) color else unlit,
                    at(angle, inner), at(angle, outer),
                    (if (long) 2.4f else 1.6f).dp.toPx(), StrokeCap.Round,
                )
                if (numbers && i % 20 == 0) {
                    val text = measurer.measure(i.toString(), label)
                    val spot = at(angle, inner - 13.dp.toPx())
                    drawText(text, topLeft = Offset(spot.x - text.size.width / 2f, spot.y - text.size.height / 2f))
                }
            }
            if (needle && share > 0f) {
                val angle = -135f + share.coerceIn(0f, 1f) * 270f
                drawLine(accent, at(angle, size.width * 0.235f), at(angle, r - size.width * 0.105f), 2.5.dp.toPx(), StrokeCap.Round)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = diameter * 0.31f),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = centre,
        )
    }
}

/**
 * The last days as one soft line over a coloured field, today at its end. A day with no value
 * breaks the line. [labels] stand under the points they belong to.
 */
@Composable
fun Wave(values: List<Double?>, labels: List<String>, color: Color, grow: Float, description: String, modifier: Modifier = Modifier) {
    val ink = Palette.Ink
    val centre = Palette.Bg
    Column(modifier.fillMaxWidth().semantics { contentDescription = description }) {
        Canvas(Modifier.fillMaxWidth().height(74.dp)) {
            val known = values.filterNotNull()
            if (known.isEmpty()) return@Canvas
            val side = 14.dp.toPx()
            val slot = (size.width - side * 2) / values.size
            val low = known.min() - 6
            val span = known.max() - known.min() + 8
            val top = 10.dp.toPx()
            val bottom = size.height - 6.dp.toPx()
            fun x(i: Int) = side + (i + 0.5f) * slot
            fun y(v: Double) = bottom - ((v - low) / span).toFloat() * (bottom - top)

            val line = Path()
            val field = Path()
            var i = 0
            while (i < values.size) {
                if (values[i] == null) {
                    i++
                    continue
                }
                var last = i
                while (last + 1 < values.size && values[last + 1] != null) last++
                // The line runs on to the edge of the screen where the week begins and ends.
                val from = if (i == 0) 0f else x(i)
                val to = if (last == values.lastIndex) size.width else x(last)
                line.moveTo(from, y(values[i]!!))
                field.moveTo(from, size.height)
                field.lineTo(from, y(values[i]!!))
                listOf(line, field).forEach { path ->
                    path.lineTo(x(i), y(values[i]!!))
                    for (n in i + 1..last) {
                        val half = (x(n - 1) + x(n)) / 2
                        path.cubicTo(half, y(values[n - 1]!!), half, y(values[n]!!), x(n), y(values[n]!!))
                    }
                }
                field.lineTo(to, y(values[last]!!))
                field.lineTo(to, size.height)
                field.close()
                i = last + 1
            }
            clipRect(right = size.width * grow) {
                drawPath(field, Brush.verticalGradient(listOf(color.copy(alpha = 0.75f), color.copy(alpha = 0.10f))))
                drawPath(line, ink, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val end = values.indexOfLast { it != null }
            if (grow > 0.95f) {
                val spot = Offset(x(end), y(values[end]!!))
                drawCircle(ink, 6.dp.toPx(), spot)
                drawCircle(centre, 3.dp.toPx(), spot)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
            labels.forEach { Text(it, Modifier.weight(1f), fontSize = fixed(13.dp), fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 1) }
        }
    }
}

/** A small line with a dot at its newest point. Gaps of more than [bridge] empty places stay open. */
@Composable
fun MiniLine(values: List<Double?>, color: Color, modifier: Modifier = Modifier, bridge: Int = 2) {
    Canvas(modifier) {
        val known = values.indices.filter { values[it] != null }
        if (known.isEmpty()) return@Canvas
        val edge = 4.dp.toPx()
        val low = known.minOf { values[it]!! }
        val span = (known.maxOf { values[it]!! } - low).takeIf { it > 0 }
        fun x(i: Int) = if (values.size == 1) size.width / 2 else edge + i * (size.width - edge * 2) / (values.size - 1)
        fun y(i: Int) = if (span == null) size.height / 2
        else size.height - edge - ((values[i]!! - low) / span).toFloat() * (size.height - edge * 2)
        val path = Path()
        known.forEachIndexed { n, i ->
            val before = known.getOrNull(n - 1)
            if (before == null || i - before > bridge + 1) {
                path.moveTo(x(i), y(i))
            } else {
                val half = (x(before) + x(i)) / 2
                path.cubicTo(half, y(before), half, y(i), x(i), y(i))
            }
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 3.2.dp.toPx(), Offset(x(known.last()), y(known.last())))
    }
}

/** The last days as bars, the newest bright. A day with no reading is only a faint foot. */
@Composable
fun MiniBars(values: List<Double?>, color: Color, grow: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val top = values.filterNotNull().maxOrNull()?.takeIf { it > 0 } ?: 1.0
        val slot = size.width / values.size
        val bar = slot * 0.68f
        val foot = 3.dp.toPx()
        values.forEachIndexed { i, value ->
            val height = if (value == null) foot else ((value / top).toFloat() * size.height * grow).coerceAtLeast(foot)
            drawRoundRect(
                color.copy(alpha = if (value == null) 0.15f else if (i == values.lastIndex) 1f else 0.38f),
                Offset(i * slot + (slot - bar) / 2, size.height - height), Size(bar, height), CornerRadius(3.dp.toPx()),
            )
        }
    }
}

/** Times as dots, a later one lower. The newest is bright. */
@Composable
fun MiniDots(values: List<Int?>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val known = values.filterNotNull()
        if (known.isEmpty()) return@Canvas
        val r = 3.5.dp.toPx()
        val low = known.min()
        val span = (known.max() - low).coerceAtLeast(1)
        val newest = values.indexOfLast { it != null }
        values.forEachIndexed { i, value ->
            if (value == null) return@forEachIndexed
            val x = r + i * (size.width - r * 2) / (values.size - 1).coerceAtLeast(1)
            val y = r + (value - low) / span.toFloat() * (size.height - r * 2)
            drawCircle(color.copy(alpha = if (i == newest) 1f else 0.42f), r, Offset(x, y))
        }
    }
}

/** A thin ring filled to [share]; [goal] marks the stretch to aim for, behind the filled part. */
@Composable
fun GoalRing(diameter: Dp, share: Float, goal: ClosedFloatingPointRange<Float>? = null, centre: @Composable ColumnScope.() -> Unit) {
    val color = Palette.Brand
    val track = Palette.Line
    val aim = Palette.Muted.copy(alpha = 0.65f)
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 5.dp.toPx()
            val box = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2, width / 2)
            fun arc(tone: Color, from: Float, to: Float) =
                drawArc(tone, -90f + 360f * from, 360f * (to - from), false, corner, box, style = Stroke(width, cap = StrokeCap.Round))
            drawArc(track, 0f, 360f, false, corner, box, style = Stroke(width))
            goal?.let { arc(aim, it.start.coerceIn(0f, 1f), it.endInclusive.coerceIn(0f, 1f)) }
            if (share > 0f) arc(color, 0f, share.coerceAtMost(1f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = centre)
    }
}

/** Where [value] stands on a line from [from] to [to], with the stretch [low] to [high] coloured. */
@Composable
fun TrackBar(value: Double?, low: Double?, high: Double?, from: Double, to: Double, color: Color, description: String) {
    val track = Palette.Line
    val dot = Palette.Ink
    val hole = Palette.Bg
    Canvas(Modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = description }) {
        val edge = 8.dp.toPx()
        val span = (to - from).takeIf { it > 0 } ?: 1.0
        fun x(v: Double) = edge + ((v - from) / span).toFloat().coerceIn(0f, 1f) * (size.width - edge * 2)
        val y = size.height / 2
        drawLine(track, Offset(edge, y), Offset(size.width - edge, y), 4.dp.toPx(), StrokeCap.Round)
        if (low != null && high != null) drawLine(color.copy(alpha = 0.6f), Offset(x(low), y), Offset(x(high), y), 8.dp.toPx(), StrokeCap.Round)
        if (value != null) {
            drawCircle(hole, 8.dp.toPx(), Offset(x(value), y))
            drawCircle(dot, 5.dp.toPx(), Offset(x(value), y))
        }
    }
}

/** Choices side by side in one pill; the chosen one is filled. */
@Composable
fun <T> PillSwitch(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, even: Boolean = true, choose: (T) -> Unit) {
    Row(modifier.clip(CircleShape).background(Palette.Ink.copy(alpha = 0.08f)).padding(3.dp).selectableGroup()) {
        options.forEach { (option, name) ->
            val on = option == selected
            Box(
                Modifier
                    .then(if (even) Modifier.weight(1f) else Modifier)
                    .heightIn(min = if (even) 42.dp else 38.dp)
                    .clip(CircleShape)
                    .background(if (on) Palette.Brand else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { if (!on) choose(option) }
                    .padding(horizontal = if (even) 4.dp else 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name, color = if (on) Palette.OnBrand else Palette.Muted, fontSize = 15.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
                )
            }
        }
    }
}

enum class Way { DOWN, UP, RIGHT, LEFT }

/** A thin arrow head: a row that opens, or one that leads somewhere. */
@Composable
fun Chevron(way: Way, size: Dp = 16.dp, color: Color = Palette.Muted) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val path = Path()
        when (way) {
            Way.DOWN -> { path.moveTo(5 * u, 9 * u); path.lineTo(12 * u, 16 * u); path.lineTo(19 * u, 9 * u) }
            Way.UP -> { path.moveTo(5 * u, 15 * u); path.lineTo(12 * u, 8 * u); path.lineTo(19 * u, 15 * u) }
            Way.RIGHT -> { path.moveTo(9 * u, 5 * u); path.lineTo(16 * u, 12 * u); path.lineTo(9 * u, 19 * u) }
            Way.LEFT -> { path.moveTo(15 * u, 5 * u); path.lineTo(8 * u, 12 * u); path.lineTo(15 * u, 19 * u) }
        }
        drawPath(path, color, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
