package com.abusaeed.rytmo.ui

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.data.Settings

/** Which folded cards the person has opened; kept between visits. */
object Folds {
    private var open by mutableStateOf<Set<String>?>(null)

    fun isOpen(context: Context, key: String) = key in (open ?: Settings(context).openCards)

    fun set(context: Context, key: String, on: Boolean) {
        val settings = Settings(context)
        val now = open ?: settings.openCards
        val next = if (on) now + key else now - key
        open = next
        settings.openCards = next
    }
}

/** A card that shows its name and one figure until it is opened. */
@Composable
fun FoldCard(
    key: String,
    title: String,
    art: Art,
    color: Color,
    value: String? = null,
    tint: Color? = color,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val open = Folds.isOpen(context, key)
    val state = if (open) tr("open", "খোলা") else tr("closed", "বন্ধ")
    TintCard(tint) {
        Box(
            Modifier
                .heightIn(min = 40.dp)
                .clickable(role = Role.Button) { Folds.set(context, key, !open) }
                .semantics { stateDescription = state },
            contentAlignment = Alignment.Center,
        ) {
            CardHead(title, art, color) {
                if (value != null) Text(value, color = color, fontFamily = NumberFont, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, maxLines = 1)
                Text(if (open) "▲" else "▼", color = Palette.Muted, fontSize = 11.sp)
            }
        }
        if (open) content()
    }
}

/** One line that keeps several cards out of the way until they are wanted. */
@Composable
fun FoldGroup(key: String, title: String, inside: String, art: Art, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val open = Folds.isOpen(context, key)
    val state = if (open) tr("open", "খোলা") else tr("closed", "বন্ধ")
    TintCard(
        null,
        Modifier.clip(CardShape).clickable(role = Role.Button) { Folds.set(context, key, !open) }.semantics { stateDescription = state },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconChip(art, Palette.Brand)
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Muted(inside)
            }
            Text(if (open) "▲" else "▼", color = Palette.Muted, fontSize = 11.sp)
        }
    }
    if (open) content()
}
