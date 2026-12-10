package dev.barrikeit.chess.ui.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * Buttons are all the same shape — what changes is the colour family and the text. The 3D
 * bottom shade is a permanent part of filled buttons (a darker band of the accent peeks out
 * beneath the face).
 *
 * Accent families map to the app's three sections:
 *   PLAY = green, PUZZLE = orange, LESSON = blue (plus a NEUTRAL grey).
 */
enum class AppAccent(val face: Color, val shade: Color) {
    PLAY(MainColorPalette.green, MainColorPalette.greenShadow), PUZZLE(
        MainColorPalette.orange,
        MainColorPalette.orangeShadow
    ),
    LESSON(MainColorPalette.blue, MainColorPalette.blueShadow), DANGER(
        MainColorPalette.red,
        MainColorPalette.redShadow
    ),
    NEUTRAL(MainColorPalette.subtleBlock, MainColorPalette.grey4),
}

/** Button sizes from the style guide. `depth` is the permanent bottom-shade thickness. */
enum class ButtonSize(
    val height: Dp,
    val corner: Dp,
    val depth: Dp,
    val hPadding: Dp,
    val textStyle: TextStyle,
) {
    LARGE(64.dp, 16.dp, 6.dp, 24.dp, AppTypography.heading2), MEDIUM(
        46.dp,
        10.dp,
        4.dp,
        16.dp,
        AppTypography.bodyHeading
    ),
    SMALL(32.dp, 8.dp, 3.dp, 12.dp, AppTypography.caption),
}

/** Shared shape/shading/content logic behind [PrimaryButton], [SecondaryButton], [TertiaryButton]. */
@Composable
internal fun BaseButton(
    text: String,
    faceColor: Color,
    shadeColor: Color,
    contentColor: Color,
    size: ButtonSize,
    enabled: Boolean,
    shaded: Boolean,
    border: BorderStroke?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(size.corner)
    val depth = if (shaded) size.depth else 0.dp

    val face = if (enabled) faceColor else MainColorPalette.subtleBlock
    val shade = if (enabled) shadeColor else MainColorPalette.grey4
    val content = if (enabled) contentColor else MainColorPalette.disabled
    val resolvedBorder = when {
        border == null -> null
        enabled -> border
        else -> BorderStroke(border.width, MainColorPalette.disabled)
    }

    // Feedback starts on press-down: the face sinks onto its shade (a flat button just shrinks a
    // touch) and springs back on release, from wherever it is if the press ends mid-travel.
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val travel by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 900f),
        label = "buttonPress",
    )
    val haptics = rememberHaptics()
    LaunchedEffect(pressed) { if (pressed && enabled) haptics.press() }

    // Outer box is the darker bottom edge; the face sits on top and is `depth` shorter.
    Box(
        modifier = modifier
            .height(size.height)
            .clip(shape)
            .background(shade)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(size.height - depth)
                .graphicsLayer {
                    if (depth > 0.dp) {
                        translationY = travel * depth.toPx()
                    } else {
                        scaleX = 1f - 0.03f * travel
                        scaleY = 1f - 0.03f * travel
                    }
                }
                .clip(shape)
                .background(face)
                .then(
                    if (resolvedBorder != null) Modifier.border(
                        resolvedBorder, shape
                    ) else Modifier,
                )
                .padding(horizontal = size.hPadding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = size.textStyle.copy(color = content, fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
