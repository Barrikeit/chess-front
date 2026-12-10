package dev.barrikeit.chess.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Shared height for the status bar and screen title bars so they line up consistently. */
val TitleBarHeight = 48.dp

/**
 * A top bar with a centered title and an optional leading back arrow.
 * Mirrors the centered layout of the in-game status bar.
 */
@Composable
fun ScreenTitleBar(
    title: String,
    modifier: Modifier = Modifier,
    background: Color = MainColorPalette.grey3,
    onBack: (() -> Unit)? = null,
    leading: @Composable RowScope.() -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    // The title is centred on the screen, not in whatever room the side slots leave over, so it
    // doesn't drift when a button or an icon appears. It only shrinks if a side gets wide.
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .height(TitleBarHeight)
            .background(background)
            .padding(horizontal = 8.dp),
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_left),
                            tint = MainColorPalette.headings,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                }
                leading()
            }
            Text(
                text = title,
                style = AppTypography.heading2,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                trailing()
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val start = measurables[0].measure(loose)
        val end = measurables[2].measure(loose)
        val titleRoom = (constraints.maxWidth - 2 * maxOf(start.width, end.width)).coerceAtLeast(0)
        val titlePlaceable = measurables[1].measure(loose.copy(maxWidth = titleRoom))
        val height = constraints.maxHeight
        layout(constraints.maxWidth, height) {
            start.placeRelative(0, (height - start.height) / 2)
            end.placeRelative(constraints.maxWidth - end.width, (height - end.height) / 2)
            titlePlaceable.placeRelative(
                (constraints.maxWidth - titlePlaceable.width) / 2,
                (height - titlePlaceable.height) / 2,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun ScreenTitleBarPreview() {
    ChessTheme {
        ScreenTitleBar(title = "Puzzles", onBack = {})
    }
}

@Preview(showBackground = true)
@Composable
internal fun ScreenTitleBarMultiItemPreview() {
    ChessTheme {
        ScreenTitleBar(title = "AjedrezIllo", leading = {
            ProfileAvatar(onClick = {}, background = MainColorPalette.green)
            Icon(
                painter = painterResource(id = R.drawable.ic_queen_black),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }, trailing = {
            Icon(
                painter = painterResource(id = R.drawable.ic_rook_black),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_knight_black),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_bishop_black),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_king_black),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        })
    }
}
