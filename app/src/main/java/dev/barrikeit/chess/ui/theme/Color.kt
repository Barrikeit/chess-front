package dev.barrikeit.chess.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * App color system (see the "Colours" style guide).
 *
 * Three accent families — each with a darker "shadow" used for the permanent 3D bottom
 * shade on buttons and for hover/pressed states:
 *   - Green  = Play    (also the default board dark square)
 *   - Orange = Puzzle
 *   - Blue   = Lesson
 *
 * Plus a neutral ramp (backgrounds + text tiers). Legacy aliases at the bottom keep older
 * code compiling while pointing at the new tokens.
 */
object MainColorPalette {
    // --- Backgrounds (deepest -> most raised) ---
    // One warm-neutral ramp for the whole app (the game screens used to be warm and the rest
    // cool). Warm greys sit comfortably next to the green board and the cream squares.
    val whiteBackground = Color(0xFFFFFFFF)
    val darkBackground = Color(0xFF141311)
    val mainBackground = Color(0xFF211F1C)
    val subtleBlock = Color(0xFF302E2A)

    // --- Text tiers ---
    // Every tier is >= 4.8:1 on the background, the bars and the cards, so none of them needs
    // to be avoided for real content. `disabled` is the one deliberately low-contrast tier.
    val headings = Color(0xFFE6E3DD)
    val subheadings = Color(0xFFC2BFB8)
    val body = Color(0xFFA8A59D)
    val descriptive = Color(0xFF9D9A92)
    val disabled = Color(0xFF6A675F)
    val caption = body
    val onAccent = Color(0xFFFFFFFF)

    // --- Green (Play) / primary accent ---
    // Accent faces are tuned so white text on them reaches 3:1 (large bold labels); each shadow is
    // the same hue ~28% darker, for the permanent bottom edge of the 3D buttons.
    val green = Color(0xFF779C4B)
    val greenShadow = Color(0xFF567036)

    // --- Orange (Puzzle) / secondary accent ---
    val orange = Color(0xFFC2843B)
    val orangeShadow = Color(0xFF8C5F2A)

    // --- Blue (Lesson) / tertiary accent ---
    val blue = Color(0xFF4A8FC2)
    val blueShadow = Color(0xFF316890)

    // --- Red (e.g. wrong / danger) ---
    val red = Color(0xFFC25B52)
    val redShadow = Color(0xFF933B34)

    /** Red for text on dark surfaces (the button red is too dark to read at body size). */
    val redText = Color(0xFFE5857B)

    val error = Color(0xFFBB4C2A)
    val loading = Color(0xFFF4F2EE)

    // --- Legacy aliases (kept so existing call sites compile) ---
    val background = mainBackground
    val button = green
    val text = Color(0xFFF4F2EE)
    val grey0 = Color(0xFF3A3733)
    val grey1 = subtleBlock
    val grey2 = Color(0xFF1A1917)
    val grey3 = Color(0xFF2A2825)
    val grey4 = darkBackground
    val alert = orange
}

/**
 * Board colours matched to chess.com's "green" board. The board green is intentionally
 * separate from the brand/accent green (which stays brighter for the Play button etc.).
 */
object BoardColorPalette {
    val grey1 = MainColorPalette.grey1
    val grey2 = MainColorPalette.grey2
    val grey3 = MainColorPalette.grey3
    val grey4 = MainColorPalette.grey4
    val background =
        MainColorPalette.background //fondo de la pantalla de partida (el mismo que el resto de la app)
    val text = Color(0xFF262421) //texto sobre la barra de turno y etiquetas de coordenadas
    val light = Color(0xFFEBECD0) //casillas claras (Default Board Light Square)
    val legalMoveLight = Color(0xFFD6D6B5) //casillas claras cuando se puede mover
    val highlightedOnLight = Color(0xFFF7F769) //casillas claras seleccionadas / ultimo movimiento
    val dark = Color(0xFF779556) //casillas oscuras (Default Board Dark Square)
    val legalMoveDark = Color(0xFF6E8C4E) //casillas oscuras cuando se puede mover
    val highlightedOnDark = Color(0xFFBACA44) //casillas oscuras seleccionadas / ultimo movimiento
    val alert = MainColorPalette.orange
    val check = Color(0xFFE5483B) //brillo bajo el rey en jaque / jaque mate
    val error = MainColorPalette.error //casilla del rey en jaque mate
}

object ColorPalette {
    val primary = MainColorPalette.green
    val primaryContainer = MainColorPalette.subtleBlock
    val onPrimary = MainColorPalette.onAccent
    val onPrimaryContainer = MainColorPalette.headings
    val inversePrimary = MainColorPalette.greenShadow

    val secondary = MainColorPalette.orange
    val secondaryContainer = MainColorPalette.subtleBlock
    val onSecondary = MainColorPalette.onAccent
    val onSecondaryContainer = MainColorPalette.headings

    val tertiary = MainColorPalette.blue
    val tertiaryContainer = MainColorPalette.subtleBlock
    val onTertiary = MainColorPalette.onAccent
    val onTertiaryContainer = MainColorPalette.headings

    val background = MainColorPalette.mainBackground
    val onBackground = MainColorPalette.headings

    val surface = MainColorPalette.mainBackground
    val onSurface = MainColorPalette.headings
    val surfaceVariant = MainColorPalette.subtleBlock
    val onSurfaceVariant = MainColorPalette.body

    val surfaceTint = MainColorPalette.green
    val inverseSurface = MainColorPalette.headings
    val inverseOnSurface = MainColorPalette.mainBackground

    val error = MainColorPalette.error
    val onError = MainColorPalette.onAccent
    val errorContainer = MainColorPalette.subtleBlock
    val onErrorContainer = MainColorPalette.headings
    val outline = MainColorPalette.descriptive
    val outlineVariant = MainColorPalette.grey2
    val scrim = Color(0xCC000000)
}
