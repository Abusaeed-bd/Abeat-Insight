package com.abusaeed.rytmo.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** True inside a [FoldList], where a fold is a row of the shared card and not a card of its own. */
private val LocalGrouped = staticCompositionLocalOf { false }

/** Several folds in one card, a line between them. The first one is given `first = true`. */
@Composable
fun FoldList(content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalGrouped provides true) {
        Column(Modifier.fillMaxWidth().card().padding(horizontal = 16.dp, vertical = 2.dp), content = content)
    }
}

/** A card that shows its name and one figure until it is opened. */
@Composable
fun FoldCard(
    key: String,
    title: String,
    value: String? = null,
    first: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val open = Folds.isOpen(context, key)
    val state = if (open) tr("open", "খোলা") else tr("closed", "বন্ধ")
    val grouped = LocalGrouped.current
    Column(if (grouped) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().card().padding(horizontal = 16.dp, vertical = 2.dp)) {
        if (grouped && !first) HorizontalDivider(color = Palette.Line)
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { Folds.set(context, key, !open) }
                .semantics { stateDescription = state }
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, Modifier.weight(1f), fontSize = 16.sp)
            if (value != null) Text(value, color = Palette.Brand, fontFamily = NumberFont, fontWeight = FontWeight.Medium, fontSize = 17.sp, maxLines = 1)
            Chevron(if (open) Way.UP else Way.DOWN)
        }
        if (open) Column(Modifier.fillMaxWidth().padding(bottom = 14.dp), content = content)
    }
}
