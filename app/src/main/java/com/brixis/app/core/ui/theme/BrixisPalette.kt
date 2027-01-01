package com.brixis.app.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class BrixisPalette(
    val name: String,
    val background: Color,
    val surface: Color,
    val boardSurface: Color,
    val emptyCell: Color,
    val gridLine: Color,
    val ghostValid: Color,
    val lineClearHighlight: Color,
    val accent: Color,
    val reviveAccent: Color,
    val blockColors: List<Color>,
)

object BrixisPalettes {
    val ClassicMidnight = BrixisPalette(
        name = "Classic Midnight",
        background = Color(0xFF0E1117),
        surface = Color(0xFF161B22),
        boardSurface = Color(0xFF1B2330),
        emptyCell = Color(0xFF232D3F),
        gridLine = Color(0xFF2E3B52),
        ghostValid = Color(0x6638BDF8),
        lineClearHighlight = Color(0xFFFDE047),
        accent = Color(0xFF38BDF8),
        reviveAccent = Color(0xFFF59E0B),
        blockColors = listOf(
            Color(0xFF22D3EE), // Cyan
            Color(0xFF3B82F6), // Royal Blue
            Color(0xFFA855F7), // Violet
            Color(0xFFF43F5E), // Rose
            Color(0xFFFB923C), // Tangerine
            Color(0xFFFACC15), // Gold
            Color(0xFF10B981), // Emerald
        ),
    )

    val NeonArcade = BrixisPalette(
        name = "Neon Arcade",
        background = Color(0xFF100E1B),
        surface = Color(0xFF181529),
        boardSurface = Color(0xFF201C36),
        emptyCell = Color(0xFF292445),
        gridLine = Color(0xFF39325E),
        ghostValid = Color(0x66F472B6),
        lineClearHighlight = Color(0xFF67E8F9),
        accent = Color(0xFFEC4899),
        reviveAccent = Color(0xFF22D3EE),
        blockColors = listOf(
            Color(0xFF06B6D4), // Electric Cyan
            Color(0xFFEC4899), // Hot Magenta
            Color(0xFF84CC16), // Acid Lime
            Color(0xFFFDE047), // Solar Yellow
            Color(0xFF8B5CF6), // Electric Violet
            Color(0xFFFF6B4A), // Coral Flame
            Color(0xFF4F7CFF), // Cobalt
        ),
    )

    val WarmAmber = BrixisPalette(
        name = "Warm Amber",
        background = Color(0xFF14110F),
        surface = Color(0xFF1D1815),
        boardSurface = Color(0xFF26201B),
        emptyCell = Color(0xFF312923),
        gridLine = Color(0xFF443930),
        ghostValid = Color(0x66F59E0B),
        lineClearHighlight = Color(0xFFFEF08A),
        accent = Color(0xFFF59E0B),
        reviveAccent = Color(0xFFFB7185),
        blockColors = listOf(
            Color(0xFFF59E0B), // Amber Gold
            Color(0xFFEA580C), // Terracotta
            Color(0xFFE11D48), // Crimson Rose
            Color(0xFFEAB308), // Honey Yellow
            Color(0xFF14B8A6), // Teal Jade
            Color(0xFF38BDF8), // Sky Slate
            Color(0xFFC084FC), // Orchid
        ),
    )

    val EmeraldDepths = BrixisPalette(
        name = "Emerald Depths",
        background = Color(0xFF0D1412),
        surface = Color(0xFF141F1C),
        boardSurface = Color(0xFF1B2A26),
        emptyCell = Color(0xFF233631),
        gridLine = Color(0xFF304A43),
        ghostValid = Color(0x6634D399),
        lineClearHighlight = Color(0xFFA7F3D0),
        accent = Color(0xFF10B981),
        reviveAccent = Color(0xFFFBBF24),
        blockColors = listOf(
            Color(0xFF34D399), // Mint Emerald
            Color(0xFF2DD4BF), // Turquoise
            Color(0xFF38BDF8), // Azure
            Color(0xFFFBBF24), // Sunburst
            Color(0xFFFB7185), // Coral
            Color(0xFF818CF8), // Periwinkle
            Color(0xFFFB923C), // Apricot
        ),
    )

    val all: List<BrixisPalette> = listOf(
        ClassicMidnight,
        NeonArcade,
        WarmAmber,
        EmeraldDepths,
    )

    fun byIndex(index: Int): BrixisPalette = all[Math.floorMod(index, all.size)]
}

val LocalBrixisPalette = staticCompositionLocalOf { BrixisPalettes.ClassicMidnight }
