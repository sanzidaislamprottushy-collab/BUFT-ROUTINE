package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// BUFT Editorial Collegiate Palette
val EmeraldDeep = Color(0xFF0E3B2E)
val EmeraldVibrant = Color(0xFF145A45)
val EmeraldLight = Color(0xFFD6EDE3)
val EmeraldOnLight = Color(0xFF07251C)

val SaffronGold = Color(0xFFC88A1E)
val SaffronSoft = Color(0xFFFAF0D7)
val SaffronDark = Color(0xFFE5A93C)

val SlateTeal = Color(0xFF28586B)
val SlateTealContainer = Color(0xFFD9ECF2)

val IvoryBackground = Color(0xFFFAF8F3)
val IvorySurface = Color(0xFFFFFFFF)
val IvorySurfaceVariant = Color(0xFFEFEDE6)
val CharcoalInk = Color(0xFF161D1A)
val MutedInk = Color(0xFF54615B)
val HairlineOutline = Color(0xFFDAD6CA)

val ForestDarkBackground = Color(0xFF0B1411)
val ForestDarkSurface = Color(0xFF13201B)
val ForestDarkSurfaceVariant = Color(0xFF1C2D27)
val CreamInk = Color(0xFFF3F1EA)
val MutedCreamInk = Color(0xFFA7B5AF)
val DarkOutline = Color(0xFF2D4039)

val ErrorCrimson = Color(0xFFBA1A1A)
val ErrorContainerLight = Color(0xFFFFDAD6)
val ErrorCoral = Color(0xFFFFB4AB)
val ErrorContainerDark = Color(0xFF93000A)

data class CoursePalette(
    val accent: Color,
    val containerLight: Color,
    val containerDark: Color,
    val onContainerLight: Color,
    val onContainerDark: Color,
)

// Distinct high-contrast color set for courses
val CoursePalettes = listOf(
    CoursePalette(
        accent = Color(0xFF0E6B52),
        containerLight = Color(0xFFE1F3EC),
        containerDark = Color(0xFF11352B),
        onContainerLight = Color(0xFF063729),
        onContainerDark = Color(0xFFA8E8D3),
    ),
    CoursePalette(
        accent = Color(0xFF29569B),
        containerLight = Color(0xFFE3ECFA),
        containerDark = Color(0xFF152949),
        onContainerLight = Color(0xFF102A54),
        onContainerDark = Color(0xFFBFD7FF),
    ),
    CoursePalette(
        accent = Color(0xFFB85D19),
        containerLight = Color(0xFFFBEDE2),
        containerDark = Color(0xFF3E210D),
        onContainerLight = Color(0xFF562807),
        onContainerDark = Color(0xFFFFCAA3),
    ),
    CoursePalette(
        accent = Color(0xFF6B3FA0),
        containerLight = Color(0xFFF0E8FA),
        containerDark = Color(0xFF2A1940),
        onContainerLight = Color(0xFF36195B),
        onContainerDark = Color(0xFFDCC3FF),
    ),
    CoursePalette(
        accent = Color(0xFF0B7285),
        containerLight = Color(0xFFE0F3F7),
        containerDark = Color(0xFF0E323A),
        onContainerLight = Color(0xFF053842),
        onContainerDark = Color(0xFFA9E5F0),
    ),
    CoursePalette(
        accent = Color(0xFFA63A50),
        containerLight = Color(0xFFFAE6EB),
        containerDark = Color(0xFF3E1620),
        onContainerLight = Color(0xFF541422),
        onContainerDark = Color(0xFFFFBFCB),
    ),
    CoursePalette(
        accent = Color(0xFF586F24),
        containerLight = Color(0xFFECF2DD),
        containerDark = Color(0xFF242E10),
        onContainerLight = Color(0xFF2B380D),
        onContainerDark = Color(0xFFCCE09C),
    ),
    CoursePalette(
        accent = Color(0xFF9E6B0D),
        containerLight = Color(0xFFFAF1D8),
        containerDark = Color(0xFF382707),
        onContainerLight = Color(0xFF4C3202),
        onContainerDark = Color(0xFFF6D58E),
    ),
)

fun paletteForIndex(index: Int): CoursePalette {
    val safeIndex = ((index % CoursePalettes.size) + CoursePalettes.size) % CoursePalettes.size
    return CoursePalettes[safeIndex]
}
