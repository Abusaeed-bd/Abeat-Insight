package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** The corner of every card. */
val CardShape = RoundedCornerShape(20.dp)

/**
 * A card: a frosted face with a fine edge on the page. [tint] colours one that is about one
 * thing or is switched on; [strong] lifts it a step.
 */
fun Modifier.card(shape: Shape = CardShape, tint: Color? = null, strong: Boolean = false): Modifier {
    var card = clip(shape).background(if (strong) Palette.GlassStrong else Palette.Glass)
    if (tint != null) card = card.background(tint.copy(alpha = 0.06f))
    return card.border(1.dp, Palette.Edge, shape)
}

/** A card that asks for something: lifted a step, with a clearer edge. */
@Composable
fun AskingCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(CardShape).background(Palette.GlassStrong)
            .border(1.dp, Palette.Brand.copy(alpha = 0.45f), CardShape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}
