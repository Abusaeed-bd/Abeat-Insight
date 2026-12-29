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
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.time.LocalTime

/** The surfaces and inks of one look. What a colour means stays the same in all of them. */
class Face(
    val light: Boolean,
    /** The page from top to bottom: it brightens to [glow] behind the week's line, then calms down. */
    val top: Color,
    val glow: Color,
    val middle: Color,
    val end: Color,
    val nav: Color,
    val brand: Color,
    val onBrand: Color,
    val ink: Color,
    val muted: Color,
    val glass: Color,
    val glassStrong: Color,
    val edge: Color,
    val line: Color,
    val card: Color,
    val elevated: Color,
    val brandSoft: Color,
)

private fun dark(
    top: Long, glow: Long, middle: Long, end: Long, nav: Long, brand: Long, muted: Long, card: Long, elevated: Long, soft: Long,
) = Face(
    light = false,
    top = Color(top), glow = Color(glow), middle = Color(middle), end = Color(end), nav = Color(nav),
    brand = Color(brand), onBrand = Color(top), ink = Color.White, muted = Color(muted),
    glass = Color.White.copy(alpha = 0.075f), glassStrong = Color.White.copy(alpha = 0.12f),
    edge = Color(brand).copy(alpha = 0.18f), line = Color.White.copy(alpha = 0.15f),
    card = Color(card), elevated = Color(elevated), brandSoft = Color(soft),
)

/** The looks a person can choose from, in Settings. */
enum class Look(val en: String, val bn: String, val face: Face) {
    BLACK(
        "Black", "কালো",
        dark(0xFF0D0D0F, 0xFF302C27, 0xFF111113, 0xFF25211D, 0xFF0A0A0C, 0xFFEAD5A8, 0xFFCDC7BD, 0xFF1F1D1B, 0xFF3A3631, 0xFF3B352A),
    ),
    NAVY(
        "Night blue", "রাতের নীল",
        dark(0xFF0A152B, 0xFF1B3861, 0xFF0C1933, 0xFF193357, 0xFF0A1426, 0xFFD6E4F8, 0xFFC6D3E6, 0xFF12264A, 0xFF2A4874, 0xFF264069),
    ),
    GREEN(
        "Deep green", "গাঢ় সবুজ",
        dark(0xFF08201B, 0xFF184639, 0xFF0A231E, 0xFF163F34, 0xFF081B17, 0xFFEBDDAE, 0xFFC3D7CE, 0xFF0F3128, 0xFF2A5A4B, 0xFF2B4B3C),
    ),
    DUSK(
        "Dusk", "গোধূলি",
        dark(0xFF1E1630, 0xFF4A2742, 0xFF1D142B, 0xFF3D253C, 0xFF1A1226, 0xFFEBD3A2, 0xFFD9CBD9, 0xFF2A1C38, 0xFF4C3459, 0xFF4A3348),
    ),
    MORNING(
        "Morning", "ভোর",
        Face(
            light = true,
            top = Color(0xFFFBF3E9), glow = Color(0xFFF3D3B4), middle = Color(0xFFF8F0E6), end = Color(0xFFF3E1D0), nav = Color(0xFFFBF5EC),
            brand = Color(0xFF7A3B2E), onBrand = Color(0xFFFFF8F0), ink = Color(0xFF2A1F2B), muted = Color(0xFF5F4F55),
            glass = Color.White.copy(alpha = 0.5f), glassStrong = Color.White.copy(alpha = 0.7f),
            edge = Color(0xFF7A3B2E).copy(alpha = 0.16f), line = Color(0xFF462828).copy(alpha = 0.17f),
            card = Color(0xFFFFFAF3), elevated = Color(0xFFEAD8C6), brandSoft = Color(0xFFEFD9CB),
        ),
    ),
}

/**
 * The colours in use. They follow [look], so a screen that reads them is drawn again when it
 * changes. [Good], [Warn] and [Bad] are only for how something is going, and every other colour
 * names a subject.
 */
object Palette {
    var look by mutableStateOf(Look.BLACK)
        private set

    /** Puts on [chosen], or the morning look between 6 am and 6 pm if [byDay]. */
    fun wear(chosen: Look, byDay: Boolean, hour: Int = LocalTime.now().hour) {
        look = if (byDay && hour in 6..17) Look.MORNING else chosen
    }

    private val face get() = look.face
    private fun of(dark: Long, light: Long) = Color(if (face.light) light else dark)

    val isLight get() = face.light
    val Bg get() = face.top
    val Nav get() = face.nav

    /** The page. It stays in place while the cards move over it. */
    val page
        get() = Brush.verticalGradient(
            0f to face.top, 0.44f to face.glow, 0.60f to face.middle, 0.82f to face.middle, 1f to face.end,
        )

    /** The frosted face of a card, and its edge. */
    val Glass get() = face.glass
    val GlassStrong get() = face.glassStrong
    val Edge get() = face.edge

    /** Solid surfaces: dialogs and menus. */
    val Card get() = face.card
    /** A step above a card: empty tracks, the box round a choice. */
    val Elevated get() = face.elevated
    val Line get() = face.line
    /** What is not lit yet on a dial or a ring. */
    val Unlit get() = face.ink.copy(alpha = if (face.light) 0.22f else 0.24f)
    val Ink get() = face.ink
    val Muted get() = face.muted

    val Brand get() = face.brand
    val OnBrand get() = face.onBrand
    val BrandSoft get() = face.brandSoft

    val Good get() = of(0xFF8FE3B0, 0xFF17633D)
    val Warn get() = of(0xFFFFC46B, 0xFF8A4700)
    val Bad get() = of(0xFFFFAE9E, 0xFFA32B22)

    val Sleep get() = of(0xFFD3BEF2, 0xFF5E3F9E)
    val LightSleep get() = of(0xFFBDB0DA, 0xFF9A83C9)
    val Rem get() = of(0xFFEAD5A8, 0xFFB9731E)
    val Deep get() = of(0xFF9A86EE, 0xFF4B3694)
    val Awake get() = face.ink
    val Heart get() = of(0xFFFFABAB, 0xFFA8303C)
    val Hrv get() = of(0xFFEBD3A2, 0xFF7A3B2E)
    val Oxygen get() = of(0xFF8FDDE6, 0xFF0F5C67)
    val Move get() = of(0xFF93DCB0, 0xFF1B6340)
    val MoveDeep get() = of(0xFFF5BC7C, 0xFF8A4700)
    val Energy get() = of(0xFFE3DC96, 0xFF5F560E)

    /** Heart rate zones 1 to 5, stronger as the effort rises. */
    fun zone(number: Int) = when (number) {
        1 -> of(0xFFFFD9BD, 0xFFD79A5C)
        2 -> of(0xFFFFBE8C, 0xFFC67A2E)
        3 -> of(0xFFFF9F5A, 0xFFB05A10)
        4 -> of(0xFFFF7F3F, 0xFF9A3F08)
        else -> of(0xFFF2611D, 0xFF7F2404)
    }
}

@OptIn(ExperimentalTextApi::class)
private fun family(font: Int) = FontFamily(
    listOf(300, 400, 500, 600, 700).map {
        Font(font, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    },
)

/** Jost for everything written in Latin letters. Bangla uses the phone's font. */
private val TextFont = family(R.font.jost)
val NumberFont = TextFont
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
        colorScheme = (if (Palette.isLight) lightColorScheme() else darkColorScheme()).copy(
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
            outline = Palette.Muted.copy(alpha = 0.6f),
            outlineVariant = Palette.Line,
            error = Palette.Bad,
        ),
        typography = Typography().inTextFont(),
        content = content,
    )
}
