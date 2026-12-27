package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** The corner of every card. */
val CardShape = RoundedCornerShape(22.dp)

/**
 * A card: a frosted face with a fine edge on the blue page. [tint] colours one that is about one
 * thing or is switched on; [strong] lifts it a step.
 */
fun Modifier.card(shape: Shape = CardShape, tint: Color? = null, strong: Boolean = false): Modifier {
    var card = clip(shape).background(if (strong) Palette.GlassStrong else Palette.Glass)
    if (tint != null) card = card.background(tint.copy(alpha = 0.06f))
    return card.border(1.dp, Palette.Edge, shape)
}

/** A mist card. What is written on it takes dark ink by itself. */
@Composable
fun PaperCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Paper.Brand,
            onPrimary = Color.White,
            surface = Paper.Face,
            onSurface = Paper.Ink,
            onSurfaceVariant = Paper.Muted,
            outline = Paper.Line,
        ),
        typography = MaterialTheme.typography,
    ) {
        CompositionLocalProvider(LocalPaper provides true, LocalContentColor provides Paper.Ink) {
            Column(
                modifier.fillMaxWidth().clip(CardShape).background(Paper.Face).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}
