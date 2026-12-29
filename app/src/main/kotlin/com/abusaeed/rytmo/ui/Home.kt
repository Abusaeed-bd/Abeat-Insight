package com.abusaeed.rytmo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("EEE · d MMM", Locale.ENGLISH)

@Composable
fun Greeting(name: String, onProfile: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileButton(name, onProfile)
        Column(Modifier.weight(1f)) {
            Text(DAY.format(LocalDay.current), color = Palette.Muted, fontSize = 14.sp, lineHeight = 18.sp)
            Text(
                name.ifBlank { "Abeat" },
                fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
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

private fun Tab.glyph() = when (this) {
    Tab.TODAY -> Glyph.TODAY
    Tab.SLEEP -> Glyph.SLEEP
    Tab.BODY -> Glyph.BODY
    Tab.ACTIVITY -> Glyph.ACTIVITY
    Tab.INSIGHTS -> Glyph.INSIGHTS
}

/** The bar below the page. The open tab is the lit one. */
@Composable
fun FloatingBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Palette.Nav)) {
        HorizontalDivider(color = Palette.Line)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp)) {
            Tab.entries.forEach { tab ->
                val on = tab == selected
                val color = if (on) Palette.Brand else Palette.Muted
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(selected = on, role = Role.Tab) { onSelect(tab) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    ArtIcon(tab.glyph(), color, 24.dp, play = if (on) Play.LOOP else Play.STILL)
                    Text(
                        tr(tab.en, tab.bn), color = color, fontSize = 13.sp, lineHeight = 16.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
