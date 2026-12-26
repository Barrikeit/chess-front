package dev.barrikeit.chess.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.R

/** Brand face: only the app wordmark uses it (see [AppTypography.pageTitle]). */
val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_extrabold, FontWeight.ExtraBold),
)

/**
 * Interface typeface. A quiet neo-grotesque close to the platform's own system fonts, so UI text
 * recedes and the board is what you look at. One variable file, four weights.
 */
@OptIn(ExperimentalTextApi::class)
val Inter = FontFamily(
    Font(R.font.inter, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.inter, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.inter, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.inter, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/**
 * Named text styles from the style guide. Each carries its default color so usages can just
 * write `style = AppTypography.pageTitle`. Override `color` on the Text when needed.
 */
object AppTypography {
    val pageTitle = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.7).sp,
        color = MainColorPalette.headings,
    )
    val heading1 = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.6).sp,
        color = MainColorPalette.headings,
    )
    val heading2 = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        color = MainColorPalette.headings,
    )
    val heading3 = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.3).sp,
        color = MainColorPalette.headings,
    )
    val bodyHeading = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.15).sp,
        color = MainColorPalette.subheadings,
    )
    val bodyText = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
        color = MainColorPalette.body,
    )
    val descriptive = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = MainColorPalette.descriptive,
    )
    val caption = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
        color = MainColorPalette.caption,
    )
}

/** Material3 type scale, mapped onto the named styles so default components use Inter. */
val Typography = Typography(
    displayLarge = AppTypography.pageTitle,
    displayMedium = AppTypography.pageTitle,
    headlineLarge = AppTypography.heading1,
    headlineMedium = AppTypography.heading1,
    headlineSmall = AppTypography.heading2,
    titleLarge = AppTypography.heading3,
    titleMedium = AppTypography.bodyHeading,
    bodyLarge = AppTypography.bodyText,
    bodyMedium = AppTypography.bodyText,
    bodySmall = AppTypography.descriptive,
    labelSmall = AppTypography.caption,
)
