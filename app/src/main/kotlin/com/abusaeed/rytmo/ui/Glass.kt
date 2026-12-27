package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** The corner of every card. */
val CardShape = RoundedCornerShape(22.dp)

/**
 * A card: a solid face with a fine edge, so nothing behind it gets between the eye and the words.
 * [tint] colours one that is about one thing or is switched on; [strong] lifts it a step.
 */
fun Modifier.card(shape: Shape = CardShape, tint: Color? = null, strong: Boolean = false): Modifier {
    var card = clip(shape).background(if (strong) Palette.Elevated else Palette.Card)
    if (tint != null) card = card.background(tint.copy(alpha = 0.06f))
    return card.border(1.dp, Palette.Line, shape)
}
