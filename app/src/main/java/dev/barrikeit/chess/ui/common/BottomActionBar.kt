package dev.barrikeit.chess.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlinx.coroutines.delay

/** One row in the action-bar dropdown: an icon + label that runs [onClick] when tapped. */
data class ActionOption(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/**
 * A bottom action bar that sits directly above the navigation bar (see chess.com's home/puzzles
 * layout). It shows a square toggle button next to a large primary button. Tapping the toggle
 * expands a full-width dropdown *upwards*, listing [options] as neutral (tertiary) buttons — an
 * extension of the navbar.
 *
 * Selecting an option runs its action and collapses the dropdown. Callers decide what the options
 * mean: they can just change a selection (the user then presses the primary button to start) or
 * navigate somewhere directly.
 */
@Composable
fun BottomActionBar(
    triggerIcon: ImageVector,
    primaryText: String,
    primaryAccent: AppAccent,
    onPrimaryClick: () -> Unit,
    options: List<ActionOption>,
    modifier: Modifier = Modifier,
    background: Color = MainColorPalette.grey3,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Grows up from the toggle that opened it, and closes faster than it opens: the system is
        // responding there, not the user deciding.
        AnimatedVisibility(
            visible = expanded && options.isNotEmpty(),
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                expandFrom = Alignment.Bottom,
            ) + fadeIn(tween(150)),
            exit = shrinkVertically(
                animationSpec = tween(150, easing = EaseOutCubic),
                shrinkTowards = Alignment.Bottom,
            ) + fadeOut(tween(100)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { index, option ->
                    // The row next to the toggle arrives first, then the rest rise after it.
                    StaggerIn(order = options.lastIndex - index) {
                        TertiaryButton(
                            text = option.label,
                            onClick = {
                                expanded = false
                                option.onClick()
                            },
                            leadingIcon = option.icon,
                            size = ButtonSize.LARGE,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Without options there is nothing to choose: the primary action stands alone.
            if (options.isNotEmpty()) {
                SquareToggle(
                    icon = if (expanded) Icons.Filled.Close else triggerIcon,
                    onClick = { expanded = !expanded },
                )
            }
            PrimaryButton(
                text = primaryText,
                onClick = {
                    expanded = false
                    onPrimaryClick()
                },
                accent = primaryAccent,
                size = ButtonSize.LARGE,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Fades a row in with a small rise, [order] x 35ms after the first. Short delays: decoration. */
@Composable
private fun StaggerIn(order: Int, content: @Composable () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(order * 35L)
        progress.animateTo(1f, tween(220, easing = EaseOutCubic))
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 8.dp.toPx()
        },
    ) { content() }
}

/** Neutral filled square that toggles the dropdown (mirrors the chess.com list / X button). */
@Composable
private fun SquareToggle(
    icon: ImageVector,
    onClick: () -> Unit,
    size: Dp = ButtonSize.LARGE.height,
) {
    val shape = RoundedCornerShape(ButtonSize.LARGE.corner)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(size)
            .pressScale(interactionSource)
            .clip(shape)
            .background(MainColorPalette.subtleBlock)
            .border(2.dp, MainColorPalette.grey4, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // The icon swaps (list <-> close) with a quick scale + fade instead of a hard cut.
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                (fadeIn(tween(150, delayMillis = 50)) + scaleIn(
                    tween(150, delayMillis = 50),
                    initialScale = 0.7f
                ))
                    .togetherWith(fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.7f))
            },
            label = "toggleIcon",
        ) { shown ->
            Icon(
                imageVector = shown,
                contentDescription = "Toggle game modes",
                tint = MainColorPalette.headings,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Preview(name = "Action bar — collapsed", showBackground = true, backgroundColor = 0xFF2A2825)
@Composable
internal fun BottomActionBarCollapsedPreview() {
    ChessTheme {
        BottomActionBar(
            triggerIcon = Icons.Filled.List,
            primaryText = "Solve problems",
            primaryAccent = AppAccent.PUZZLE,
            onPrimaryClick = {},
            options = listOf(
                ActionOption("Daily puzzle", Icons.Filled.Today) {},
                ActionOption("Puzzle rush", Icons.Filled.Whatshot) {},
                ActionOption("Puzzle battle", Icons.Filled.Shield) {},
                ActionOption("Custom", Icons.Filled.Tune) {},
            ),
        )
    }
}

@Preview(name = "Action bar — expanded", showBackground = true, backgroundColor = 0xFF2A2825)
@Composable
internal fun BottomActionBarExpandedPreview() {
    // Static preview of the expanded list (TertiaryButton rows) above the action row.
    ChessTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MainColorPalette.grey3)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                ActionOption("Daily puzzle", Icons.Filled.Today) {},
                ActionOption("Puzzle rush", Icons.Filled.Whatshot) {},
                ActionOption("Puzzle battle", Icons.Filled.Shield) {},
                ActionOption("Custom", Icons.Filled.Tune) {},
            ).forEach { option ->
                TertiaryButton(
                    text = option.label,
                    onClick = {},
                    leadingIcon = option.icon,
                    size = ButtonSize.LARGE,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SquareToggle(icon = Icons.Filled.List, onClick = {})
                PrimaryButton(
                    text = "Solve problems",
                    onClick = {},
                    accent = AppAccent.PUZZLE,
                    size = ButtonSize.LARGE,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
