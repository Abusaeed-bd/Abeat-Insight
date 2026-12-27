package com.abusaeed.rytmo.ui

import com.abusaeed.rytmo.data.Accent

/** What changes with the chosen accent: buttons, icons and the sleep shades. Page and text colours never do. */
class Tones(
    val brand: Long,
    val onBrand: Long,
    val brandSoft: Long,
    val sleep: Long,
    val rem: Long,
    val deep: Long,
    val buttonTop: Long,
    val buttonBottom: Long,
)

class Look(val night: Tones, val day: Tones)

fun Accent.label(): Pair<String, String> = when (this) {
    Accent.GREEN -> "Forest" to "সবুজ"
    Accent.OCEAN -> "Ocean" to "ওশান"
    Accent.PLUM -> "Plum" to "বেগুনি"
    Accent.SUNSET -> "Sunset" to "গোধূলি"
    Accent.ROSE -> "Rose" to "গোলাপি"
    Accent.GRAPHITE -> "Graphite" to "গ্রাফাইট"
}

fun lookOf(accent: Accent): Look = when (accent) {
    Accent.GREEN -> GREEN
    Accent.OCEAN -> OCEAN
    Accent.PLUM -> PLUM
    Accent.SUNSET -> SUNSET
    Accent.ROSE -> ROSE
    Accent.GRAPHITE -> GRAPHITE
}

private val GREEN = Look(
    night = Tones(
        brand = 0xFFCFE3B4,
        onBrand = 0xFF13291F,
        brandSoft = 0xFF37583F,
        sleep = 0xFFD7E8BC,
        rem = 0xFF9DBE80,
        deep = 0xFF6E9A63,
        buttonTop = 0xFFE2F0CB,
        buttonBottom = 0xFFB9D29A,
    ),
    day = Tones(
        brand = 0xFF3F6B45,
        onBrand = 0xFFFFFFFF,
        brandSoft = 0xFFD9E9CB,
        sleep = 0xFF4F7A45,
        rem = 0xFF7FA56B,
        deep = 0xFF2F5233,
        buttonTop = 0xFF3F6B45,
        buttonBottom = 0xFF3F6B45,
    ),
)

private val OCEAN = Look(
    night = Tones(
        brand = 0xFF9FE7EF,
        onBrand = 0xFF04253A,
        brandSoft = 0xFF265578,
        sleep = 0xFFB4EDF3,
        rem = 0xFF5BBBD8,
        deep = 0xFF2E86B8,
        buttonTop = 0xFFD2F6F9,
        buttonBottom = 0xFF7ED2E2,
    ),
    day = Tones(
        brand = 0xFF266082,
        onBrand = 0xFFFFFFFF,
        brandSoft = 0xFFCCDFEB,
        sleep = 0xFF327195,
        rem = 0xFF5D96B7,
        deep = 0xFF1C465F,
        buttonTop = 0xFF29698E,
        buttonBottom = 0xFF225877,
    ),
)

private val PLUM = Look(
    night = Tones(
        brand = 0xFFBCA4F4,
        onBrand = 0xFF190F29,
        brandSoft = 0xFF493767,
        sleep = 0xFFC6B2F5,
        rem = 0xFF8B69D8,
        deep = 0xFF7E5FB5,
        buttonTop = 0xFFDED2F9,
        buttonBottom = 0xFFA184E6,
    ),
    day = Tones(
        brand = 0xFF4A2E7A,
        onBrand = 0xFFFFFFFF,
        brandSoft = 0xFFD8CEE8,
        sleep = 0xFF593B8C,
        rem = 0xFF8065AF,
        deep = 0xFF362259,
        buttonTop = 0xFF513285,
        buttonBottom = 0xFF432A6F,
    ),
)

private val SUNSET = Look(
    night = Tones(
        brand = 0xFFFCC29C,
        onBrand = 0xFF29140F,
        brandSoft = 0xFF674137,
        sleep = 0xFFFDCBAA,
        rem = 0xFFE4935D,
        deep = 0xFFB5705F,
        buttonTop = 0xFFFEE1CD,
        buttonBottom = 0xFFF1A979,
    ),
    day = Tones(
        brand = 0xFF824226,
        onBrand = 0xFFFFFFFF,
        brandSoft = 0xFFEBD5CC,
        sleep = 0xFF955032,
        rem = 0xFFB7785D,
        deep = 0xFF5F301C,
        buttonTop = 0xFF8E4829,
        buttonBottom = 0xFF773C22,
    ),
)

private val ROSE = Look(
    night = Tones(
        brand = 0xFFF5A3BE,
        onBrand = 0xFF28101A,
        brandSoft = 0xFF66384C,
        sleep = 0xFFF6B1C8,
        rem = 0xFFD9688E,
        deep = 0xFFB36084,
        buttonTop = 0xFFFAD1DF,
        buttonBottom = 0xFFE783A4,
    ),
    day = Tones(
        brand = 0xFF7D2C4C,
        onBrand = 0xFFFFFFFF,
        brandSoft = 0xFFE9CED9,
        sleep = 0xFF8E385B,
        rem = 0xFFB16282,
        deep = 0xFF5B2037,
        buttonTop = 0xFF883053,
        buttonBottom = 0xFF712845,
    ),
)

private val GRAPHITE = Look(
    night = Tones(
        brand = 0xFFBDCBDB,
        onBrand = 0xFF181B21,
        brandSoft = 0xFF474D57,
        sleep = 0xFFC7D3E1,
        rem = 0xFF8B9FB6,
        deep = 0xFF7B8699,
        buttonTop = 0xFFDEE5ED,
        buttonBottom = 0xFFA2B4C8,
    ),
    day = Tones(
        brand = 0xFF455063,
        onBrand = 0xFFFFFFFF,
        brandSoft = 0xFFD6DAE0,
        sleep = 0xFF535F74,
        rem = 0xFF7B8698,
        deep = 0xFF323A48,
        buttonTop = 0xFF4B576C,
        buttonBottom = 0xFF3F495A,
    ),
)
