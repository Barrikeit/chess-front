package dev.barrikeit.chess.ui.games.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.preview.sampleGameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import kotlinx.coroutines.delay

private val BubbleSlotHeight = 48.dp
private val BubbleColor = Color(0xFFE9E9E3)
private val BubbleTextColor = Color(0xFF222426)

/**
 * A speech bubble above the opponent's avatar that announces each move as it is played, then goes
 * away. Its space is always reserved so the board never shifts when it appears.
 */
@Composable
fun MoveBubble(gameState: GameState) {
    val snapshot = gameState.currentSnapshotState
    val move = snapshot.lastMove
    // Keep the last text while the bubble fades out.
    var text by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(snapshot) {
        if (move == null) {
            visible = false
        } else {
            text = move.toString(useFigurineNotation = false, includeResult = false)
            visible = true
            delay(2500)
            visible = false
        }
    }
    MoveBubbleContent(text = text, visible = visible)
}

/** The bubble itself, without the timing: shown or hidden by [visible]. */
@Composable
fun MoveBubbleContent(
    text: String,
    visible: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(BubbleSlotHeight)
            .padding(start = 8.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        AnimatedVisibility(
            visible = visible,
            // Grows out of the corner nearest the avatar, never from nothing.
            enter = fadeIn(tween(150)) + scaleIn(
                tween(200, easing = EaseOutCubic),
                initialScale = 0.85f,
                transformOrigin = TransformOrigin(0.1f, 1f),
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                tween(120, easing = EaseOutCubic),
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.1f, 1f),
            ),
        ) {
            Box(contentAlignment = Alignment.BottomStart) {
                Text(
                    text = text,
                    color = BubbleTextColor,
                    style = AppTypography.bodyHeading,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BubbleColor)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
                // Tail pointing down at the avatar (50dp wide, so its centre is 25dp in).
                Box(
                    modifier = Modifier
                        .padding(start = 19.dp)
                        .size(12.dp)
                        .rotate(45f)
                        .background(BubbleColor),
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun MoveBubbleContentPreview() {
    ChessTheme { MoveBubbleContent(text = "Nf6", visible = true) }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun MoveBubblePreview() {
    ChessTheme { MoveBubble(gameState = sampleGameState().gameState) }
}
