package com.abusaeed.rytmo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.abusaeed.rytmo.R
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * One look, built on five blues: navy #001B48, deep #02457A, ocean #018ABE, sky #97CADB and
 * mist #D6E8EE. The page runs from navy down to deep blue with frosted cards on it, and a few
 * things that ask for attention sit on mist (see [Paper]). [Good], [Warn] and [Bad] are only for
 * how something is going, and every other colour names a subject.
 */
object Palette {
    val Navy = Color(0xFF001B48)
    val Deep02 = Color(0xFF02457A)
    val Ocean = Color(0xFF018ABE)
    val Sky = Color(0xFF97CADB)
    val Mist = Color(0xFFD6E8EE)

    /** The page, top and bottom. */
    val Bg = Navy
    val BgEnd = Color(0xFF023766)

    /** The frosted face of a card, and its edge. */
    val Glass = Color(0x18D6E8EE)
    val GlassStrong = Color(0x26D6E8EE)
    val Edge = Color(0x2697CADB)

    /** Solid surfaces: dialogs and menus. */
    val Card = Color(0xFF0B3260)
    /** A step above a card: empty tracks, the box round a choice. */
    val Elevated = Color(0xFF184678)
    val Line = Color(0x3897CADB)
    val Ink = Color(0xFFFFFFFF)
    val Muted = Color(0xFFC3DDEA)
    val NavInk = Color(0xFFA9C6DA)

    val Brand = Color(0xFFA6D8EA)
    val OnBrand = Navy
    val BrandSoft = Color(0xFF0A5C92)

    val Good = Color(0xFF8CEBAA)
    val Warn = Color(0xFFFFD07A)
    val Bad = Color(0xFFFFB1A6)

    val Sleep = Color(0xFFB9E2F0)
    val Rem = Color(0xFF52B7DE)
    val Deep = Color(0xFF2A9ECF)
    val Awake = Color(0xFFFFFFFF)
    val Heart = Color(0xFFFFB4A2)
    val Hrv = Color(0xFFDCC6F5)
    val Oxygen = Color(0xFF86E3D4)
    val Move = Color(0xFFF6D98E)
    val MoveDeep = Color(0xFFF5AE70)
    val Energy = Color(0xFFCDEB8B)

    /** Heart rate zones 1 to 5, stronger as the effort rises. */
    fun zone(number: Int) = when (number) {
        1 -> Color(0xFFFFD9BD)
        2 -> Color(0xFFFFBE8C)
        3 -> Color(0xFFFF9F5A)
        4 -> Color(0xFFFF7F3F)
        else -> Color(0xFFF2611D)
    }
}

/** The colours of things written on a mist card. */
object Paper {
    val Face = Palette.Mist
    val Tile = Color(0xFFEAF3F7)
    val Ink = Palette.Navy
    val Muted = Color(0xFF2B5078)
    val Line = Color(0xFFA9C8D9)
    val Brand = Palette.Deep02
    val Good = Color(0xFF0B6130)
    val Warn = Color(0xFF7E4400)
    val Bad = Color(0xFF9E1B23)
}

/** True inside a mist card, where the bright colours of the page would be too faint. */
val LocalPaper = staticCompositionLocalOf { false }

@OptIn(ExperimentalTextApi::class)
private fun family(font: Int) = FontFamily(
    listOf(300, 400, 500, 600, 700).map {
        Font(font, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    },
)

/** Outfit for numbers, Plus Jakarta Sans for everything else. Bangla uses the phone's font. */
val NumberFont = family(R.font.outfit)
private val TextFont = family(R.font.jakarta)
val HeadingFont = TextFont

private fun Typography.inTextFont() = Typography(
    displayLarge = displayLarge.copy(fontFamily = TextFont),
    displayMedium = displayMedium.copy(fontFamily = TextFont),
    displaySmall = displaySmall.copy(fontFamily = TextFont),
    headlineLarge = headlineLarge.copy(fontFamily = TextFont),
    headlineMedium = headlineMedium.copy(fontFamily = TextFont),
    headlineSmall = headlineSmall.copy(fontFamily = TextFont),
    titleLarge = titleLarge.copy(fontFamily = TextFont),
    titleMedium = titleMedium.copy(fontFamily = TextFont),
    titleSmall = titleSmall.copy(fontFamily = TextFont),
    bodyLarge = bodyLarge.copy(fontFamily = TextFont, letterSpacing = 0.sp),
    bodyMedium = bodyMedium.copy(fontFamily = TextFont),
    bodySmall = bodySmall.copy(fontFamily = TextFont),
    labelLarge = labelLarge.copy(fontFamily = TextFont),
    labelMedium = labelMedium.copy(fontFamily = TextFont),
    labelSmall = labelSmall.copy(fontFamily = TextFont),
)

@Composable
fun RytmoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme().copy(
            primary = Palette.Brand,
            onPrimary = Palette.OnBrand,
            secondaryContainer = Palette.BrandSoft,
            onSecondaryContainer = Palette.Ink,
            background = Palette.Bg,
            onBackground = Palette.Ink,
            surface = Palette.Card,
            onSurface = Palette.Ink,
            onSurfaceVariant = Palette.Muted,
            surfaceVariant = Palette.Elevated,
            surfaceContainer = Palette.Card,
            surfaceContainerHigh = Palette.Card,
            surfaceContainerLow = Palette.Card,
            surfaceContainerHighest = Palette.Elevated,
            outline = Palette.Line,
        ),
        typography = Typography().inTextFont(),
        content = content,
    )
}
