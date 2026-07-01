package dev.barrikeit.chess.ui.theme

import androidx.compose.ui.graphics.Color
import dev.barrikeit.chess.ui.theme.MainColorPalette.darkBackground
import dev.barrikeit.chess.ui.theme.MainColorPalette.subtleBlock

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
    // --- Backgrounds (dark -> elevated) ---
    val whiteBackground = Color(0xFFFFFFFF)
    val darkBackground = Color(0xFF0E0F11)
    val mainBackground = Color(0xFF17181B)
    val subtleBlock = Color(0xFF24262B)

    // --- Text tiers ---
    val headings = Color(0xFFC9CDD2)
    val subheadings = Color(0xFFA2A8AE)
    val body = Color(0xFF878D94)
    val descriptive = Color(0xFF5E646B)
    val caption = Color(0xFFA9B765)
    val onAccent = Color(0xFFFFFFFF)

    // --- Green (Play) / primary accent ---
    val green = Color(0xFF7FA650)
    val greenShadow = Color(0xFF5A7838)

    // --- Orange (Puzzle) / secondary accent ---
    val orange = Color(0xFFC68A43)
    val orangeShadow = Color(0xFF936230)

    // --- Blue (Lesson) / tertiary accent ---
    val blue = Color(0xFF4A8FC2)
    val blueShadow = Color(0xFF34688F)

    // --- Red (e.g. wrong / danger) ---
    val red = Color(0xFFC25B52)
    val redShadow = Color(0xFF8E403A)

    val error = Color(0xFFBB4C2A)
    val loading = Color(0xFFEDF2F4)

    // --- Legacy aliases (kept so existing call sites compile) ---
    val background = mainBackground
    val button = green
    val text = Color(0xFFE9EBED)
    val grey0 = Color(0xFF37383C)
    val grey1 = subtleBlock
    val grey2 = Color(0xFF1C1E21)
    val grey3 = Color(0xFF1E2024)
    val grey4 = darkBackground
    val alert = orange
}

/**
 * Board colours matched to chess.com's "green" board. The board green is intentionally
 * separate from the brand/accent green (which stays brighter for the Play button etc.).
 */
object BoardColorPalette {
    val grey1 = Color(0xFF24262B)
    val grey2 = Color(0xFF1E2024)
    val grey3 = Color(0xFF17181B)
    val grey4 = Color(0xFF0E0F11)
    val background = Color(0xFF262421) //fondo del tablero (chess.com warm dark)
    val text = Color(0xFF262421) //etiquetas de coordenadas
    val light = Color(0xFFEBECD0) //casillas claras (Default Board Light Square)
    val legalMoveLight = Color(0xFFD6D6B5) //casillas claras cuando se puede mover
    val highlightedOnLight = Color(0xFFF7F769) //casillas claras seleccionadas / ultimo movimiento
    val dark = Color(0xFF779556) //casillas oscuras (Default Board Dark Square)
    val legalMoveDark = Color(0xFF6E8C4E) //casillas oscuras cuando se puede mover
    val highlightedOnDark = Color(0xFFBACA44) //casillas oscuras seleccionadas / ultimo movimiento
    val alert = MainColorPalette.orange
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
