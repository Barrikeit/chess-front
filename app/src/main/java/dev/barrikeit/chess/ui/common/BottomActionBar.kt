package dev.barrikeit.chess.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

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
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SquareToggle(
                icon = if (expanded) Icons.Filled.Close else triggerIcon,
                onClick = { expanded = !expanded },
            )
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

/** Neutral filled square that toggles the dropdown (mirrors the chess.com list / X button). */
@Composable
private fun SquareToggle(
    icon: ImageVector,
    onClick: () -> Unit,
    size: Dp = ButtonSize.LARGE.height,
) {
    val shape = RoundedCornerShape(ButtonSize.LARGE.corner)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(MainColorPalette.subtleBlock)
            .border(2.dp, MainColorPalette.grey4, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Toggle game modes",
            tint = MainColorPalette.headings,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Preview(name = "Action bar — collapsed", showBackground = true, backgroundColor = 0xFF1E2024)
@Composable
private fun BottomActionBarCollapsedPreview() {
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

@Preview(name = "Action bar — expanded", showBackground = true, backgroundColor = 0xFF1E2024)
@Composable
private fun BottomActionBarExpandedPreview() {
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
