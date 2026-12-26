package dev.barrikeit.chess.ui.games.online

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.games.components.CapturedPieces
import dev.barrikeit.chess.ui.games.states.GameMetaData
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Under this the clock of the player to move turns red. */
internal const val LOW_TIME_MILLIS = 20_000L

/**
 * A player above or below the board: who they are, whose turn it is, what they have captured, and
 * how much time they have left.
 *
 *  - The avatar is the person's initial on a tile in the colour of their pieces.
 *  - The side to move is lit three ways at once (a ring on the avatar, a raised row, a filled
 *    clock), so the turn reads at a glance and doesn't depend on colour alone: the clock also
 *    carries an icon.
 *  - The clock has a fixed width and tabular figures, so it doesn't shift as the digits change.
 */
@Composable
internal fun PlayerTag(
    name: String,
    side: Side,
    isMe: Boolean,
    active: Boolean,
    clockText: String,
    lowTime: Boolean,
    gameState: GameState,
    modifier: Modifier = Modifier,
) {
    // A turn changes a few times a minute: a short ease, so the highlight follows without flashing.
    val raised by animateColorAsState(
        targetValue = if (active) MainColorPalette.subtleBlock else Color.Transparent,
        animationSpec = tween(200),
        label = "tagRaised",
    )
    val turn = stringResource(R.string.online_turn_description, name)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(raised)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { if (active) contentDescription = turn },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TagAvatar(name = name, side = side, active = active)
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = name,
                    style = AppTypography.bodyHeading.copy(color = MainColorPalette.headings),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isMe) YouBadge()
            }
            // Always as tall as one line of pieces, so the tag doesn't grow with the first capture.
            Box(modifier = Modifier.heightIn(min = 22.dp), contentAlignment = Alignment.CenterStart) {
                CapturedPieces(
                    gameState = gameState,
                    capturedBy = side,
                    arrangement = Arrangement.Start,
                    scoreAlignment = Alignment.End,
                    background = Color.Transparent,
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        ClockChip(text = clockText, active = active, low = lowTime)
    }
}

/** The person's initial on a tile in their colour; a ring grows around it while it is their turn. */
@Composable
private fun TagAvatar(name: String, side: Side, active: Boolean) {
    val ring by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(200),
        label = "avatarRing",
    )
    val face = if (side == Side.WHITE) MainColorPalette.whiteBackground else MainColorPalette.darkBackground
    val ink = if (side == Side.WHITE) MainColorPalette.darkBackground else MainColorPalette.whiteBackground
    val ringColor = MainColorPalette.green
    Box(
        modifier = Modifier
            .size(54.dp)
            .drawBehind {
                if (ring > 0f) {
                    drawRoundRect(
                        color = ringColor.copy(alpha = ring),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(face),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initialOf(name),
                color = ink,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun YouBadge() {
    Text(
        text = stringResource(R.string.online_you_tag).uppercase(),
        style = AppTypography.caption.copy(
            color = MainColorPalette.green,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp,
        ),
        modifier = Modifier
            .clip(CircleShape)
            .background(MainColorPalette.green.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/**
 * The clock. Filled green while it is running, red when it is running low, flat grey otherwise.
 * Fixed width and tabular figures: `9:05` to `0:07.4` must not move the layout around it.
 */
@Composable
private fun ClockChip(text: String, active: Boolean, low: Boolean) {
    val fill by animateColorAsState(
        targetValue = when {
            active && low -> MainColorPalette.red
            active -> MainColorPalette.green
            else -> MainColorPalette.subtleBlock
        },
        animationSpec = tween(200),
        label = "clockFill",
    )
    val ink by animateColorAsState(
        targetValue = if (active) MainColorPalette.onAccent else MainColorPalette.body,
        animationSpec = tween(200),
        label = "clockInk",
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .widthIn(min = 96.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (active) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    tint = ink,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            color = ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            style = AppTypography.bodyHeading.copy(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End,
        )
    }
}

internal fun initialOf(name: String?): String =
    name?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 400)
@Composable
internal fun PlayerTagPreview() {
    val state = GameState(gameMetaData = GameMetaData.createWithDefaults(), states = listOf(dev.barrikeit.chess.ui.games.states.GameSnapshotState()))
    ChessTheme {
        Column {
            PlayerTag("quentin", Side.BLACK, isMe = false, active = false, clockText = "9:56", lowTime = false, gameState = state)
            PlayerTag("barrikeit", Side.WHITE, isMe = true, active = true, clockText = "9:41", lowTime = false, gameState = state)
            PlayerTag("a-rather-long-username-here", Side.BLACK, isMe = false, active = true, clockText = "0:07.4", lowTime = true, gameState = state)
        }
    }
}
