package dev.barrikeit.chess.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.R

/** Primary typeface for the whole app (see the "Typography" style guide). */
val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_extrabold, FontWeight.ExtraBold),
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
        fontFamily = Montserrat,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
        color = MainColorPalette.headings,
    )
    val heading2 = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        color = MainColorPalette.headings,
    )
    val heading3 = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        color = MainColorPalette.headings,
    )
    val bodyHeading = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = MainColorPalette.subheadings,
    )
    val bodyText = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = MainColorPalette.body,
    )
    val descriptive = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        color = MainColorPalette.descriptive,
    )
    val caption = TextStyle(
        fontFamily = Montserrat,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        color = MainColorPalette.caption,
    )
}

/** Material3 type scale, mapped onto the named styles so default components use Montserrat. */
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
