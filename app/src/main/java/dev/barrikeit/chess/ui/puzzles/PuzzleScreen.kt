package dev.barrikeit.chess.ui.puzzles

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.PrimaryButton
import dev.barrikeit.chess.ui.games.components.Board
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlinx.coroutines.delay

private val BubbleColor = Color(0xFFE9E9E3)
private val BubbleTitleColor = Color(0xFF222426)
private val BubbleMessageColor = Color(0xFF53565B)

// Fixed area reserved for the bubble so the board never shifts when the bubble grows.
private val BubbleAreaHeight = 88.dp

// Empty space above vs. below the board.
private const val SpaceAboveBoard = 0.75f
private const val SpaceBelowBoard = 1.25f

/**
 * Renders and drives a single puzzle. A teacher-style chat bubble (avatar + speech bubble)
 * gives the instruction and the correct/incorrect feedback; the board sits below it, and the
 * action bar adapts to the solve state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(
    puzzleId: Int,
    modifier: Modifier = Modifier,
    onNextPuzzle: () -> Unit = {},
    viewModel: PuzzleScreenViewModel = viewModel(),
) {
    // Bumping the restart token reloads the puzzle (and replays the intro move).
    var restartToken by remember { mutableStateOf(0) }
    LaunchedEffect(puzzleId, restartToken) {
        viewModel.load(puzzleId)
        delay(600)
        viewModel.playSetup()
    }

    val state by viewModel.state
    val status by viewModel.status
    val puzzle = viewModel.currentPuzzle
    val available = puzzle != null && status != PuzzleStatus.UNAVAILABLE

    // Orient the board so the side the player moves is at the bottom. The intro (setup) move
    // is the opponent's, so the player is whoever is NOT to move in the initial position.
    val isFlipped = puzzle?.let { p ->
        val playerSide =
            if (p.setupMove != null) p.initialState.turn.opposite() else p.initialState.turn
        playerSide == Side.BLACK
    } ?: false

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MainColorPalette.background,
        bottomBar = {
            if (available) {
                PuzzleNavBar(
                    status = status,
                    hasPrev = state.gameState.hasPrevIndex,
                    hasNext = state.gameState.hasNextIndex,
                    onTip = { /* hints need an engine; placeholder for now */ },
                    onPrev = { viewModel.gameController.stepBackward() },
                    onNext = { viewModel.gameController.stepForward() },
                    onAnalysis = { /* analysis board not built yet */ },
                    onSolution = { /* reveal solution — not built yet */ },
                    onShow = { /* show the move — not built yet */ },
                    onNextPuzzle = onNextPuzzle,
                    onUndoWrong = { viewModel.retryWrongMove() },
                    onRestart = { restartToken++ },
                )
            }
        },
    ) { innerPadding ->
        if (puzzle == null || status == PuzzleStatus.UNAVAILABLE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "This puzzle is coming soon.",
                    style = AppTypography.bodyText,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Spacer(modifier = Modifier.weight(SpaceAboveBoard))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BubbleAreaHeight),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    FeedbackBubble(status = status, instruction = puzzle.description)
                }

                Board(
                    gameScreenState = state,
                    gameController = viewModel.gameController,
                    isFlipped = isFlipped,
                )

                Spacer(modifier = Modifier.weight(SpaceBelowBoard))
            }
        }
    }
}

/** A teacher-style chat bubble: an avatar with a speech bubble carrying the message. */
@Composable
private fun FeedbackBubble(
    status: PuzzleStatus,
    instruction: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        // Bottom-aligned so the avatar stays fixed just above the board while the bubble
        // grows upward when it has more lines.
        verticalAlignment = Alignment.Bottom,
    ) {
        // Avatar (the "teacher"); we don't have the artwork, so the opponent icon stands in.
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MainColorPalette.subtleBlock),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MainColorPalette.body,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(modifier = Modifier.width(8.dp))

        // Speech bubble with a little tail pointing back at the avatar (near the bottom, so
        // it keeps pointing at the avatar as the bubble grows upward).
        Box(contentAlignment = Alignment.BottomStart) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-4).dp, y = (-16).dp)
                    .size(12.dp)
                    .rotate(45f)
                    .background(BubbleColor),
            )
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(BubbleColor)
                    .animateContentSize(
                        spring(
                            dampingRatio = 1f,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                // The message changes in place (instruction -> solved / incorrect): it cross-fades
                // with a small rise, and the bubble resizes on a spring rather than jumping.
                AnimatedContent(
                    targetState = status,
                    transitionSpec = {
                        (fadeIn(tween(180, delayMillis = 60)) + slideInVertically(
                            tween(
                                220,
                                easing = EaseOutCubic
                            )
                        ) { it / 4 })
                            .togetherWith(fadeOut(tween(100)))
                    },
                    label = "feedbackBubble",
                ) { shown ->
                    BubbleText(status = shown, instruction = instruction)
                }
            }
        }
    }
}

/** The text of the feedback bubble for one [status]. */
@Composable
private fun BubbleText(
    status: PuzzleStatus,
    instruction: String,
) {
    val title = when (status) {
        PuzzleStatus.SOLVED -> "Solved!"
        PuzzleStatus.WRONG -> "Incorrect"
        else -> instruction
    }
    val message = when (status) {
        PuzzleStatus.SOLVED -> "Well done!"
        PuzzleStatus.WRONG -> "That wasn’t the right move."
        else -> null
    }
    val icon = when (status) {
        PuzzleStatus.SOLVED -> Icons.Filled.CheckCircle
        PuzzleStatus.WRONG -> Icons.Filled.Cancel
        else -> null
    }
    val iconTint =
        if (status == PuzzleStatus.SOLVED) MainColorPalette.green else MainColorPalette.red

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text = title, style = AppTypography.bodyHeading.copy(color = BubbleTitleColor))
        }
        if (message != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = message, style = AppTypography.bodyText.copy(color = BubbleMessageColor))
        }
    }
}

@Composable
private fun PuzzleNavBar(
    status: PuzzleStatus,
    hasPrev: Boolean,
    hasNext: Boolean,
    onTip: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onAnalysis: () -> Unit,
    onSolution: () -> Unit,
    onShow: () -> Unit,
    onNextPuzzle: () -> Unit,
    onUndoWrong: () -> Unit,
    onRestart: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MainColorPalette.background)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (status == PuzzleStatus.IN_PROGRESS) {
            Arrangement.SpaceEvenly
        } else {
            Arrangement.spacedBy(4.dp)
        },
    ) {
        when (status) {
            PuzzleStatus.SOLVED -> {
                NavItem(icon = Icons.Filled.Search, label = "Analysis", onClick = onAnalysis)
                PrimaryButton(
                    text = "Next",
                    onClick = onNextPuzzle,
                    accent = AppAccent.PLAY,
                    leadingIcon = Icons.Filled.ArrowForward,
                    modifier = Modifier.weight(1f),
                )
                NavItem(icon = Icons.Filled.Refresh, label = "Retry", onClick = onRestart)
            }

            PuzzleStatus.WRONG -> {
                NavItem(icon = Icons.Filled.Search, label = "Solution", onClick = onSolution)
                NavItem(icon = Icons.Filled.Visibility, label = "Show", onClick = onShow)
                NavItem(
                    icon = Icons.Filled.ArrowForward,
                    label = "Next",
                    onClick = onNext,
                    enabled = hasNext
                )
                PrimaryButton(
                    text = "Retry",
                    onClick = onUndoWrong,
                    accent = AppAccent.DANGER,
                    leadingIcon = Icons.Filled.Refresh,
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                NavItem(icon = Icons.Filled.Lightbulb, label = "Tip", onClick = onTip)
                NavItem(
                    icon = Icons.Filled.ChevronLeft,
                    label = "Previous",
                    onClick = onPrev,
                    enabled = hasPrev
                )
                NavItem(
                    icon = Icons.Filled.ChevronRight,
                    label = "Next",
                    onClick = onNext,
                    enabled = hasNext
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MainColorPalette.headings else MainColorPalette.disabled,
            modifier = Modifier.size(26.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = AppTypography.caption.copy(
                color = if (enabled) MainColorPalette.body else MainColorPalette.disabled,
            ),
        )
    }
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun FeedbackBubblePreview() {
    ChessTheme {
        Column(
            modifier = Modifier
                .background(MainColorPalette.background)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FeedbackBubble(
                status = PuzzleStatus.IN_PROGRESS,
                instruction = "White to move. Mate in one."
            )
            FeedbackBubble(status = PuzzleStatus.SOLVED, instruction = "")
            FeedbackBubble(status = PuzzleStatus.WRONG, instruction = "")
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun PuzzleNavBarPreview() {
    ChessTheme {
        Column(
            modifier = Modifier.background(MainColorPalette.background),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PuzzleNavBar(
                status = PuzzleStatus.IN_PROGRESS, hasPrev = true, hasNext = false,
                onTip = {}, onPrev = {}, onNext = {}, onAnalysis = {},
                onSolution = {}, onShow = {}, onNextPuzzle = {}, onUndoWrong = {}, onRestart = {},
            )
            PuzzleNavBar(
                status = PuzzleStatus.SOLVED, hasPrev = true, hasNext = false,
                onTip = {}, onPrev = {}, onNext = {}, onAnalysis = {},
                onSolution = {}, onShow = {}, onNextPuzzle = {}, onUndoWrong = {}, onRestart = {},
            )
            PuzzleNavBar(
                status = PuzzleStatus.WRONG, hasPrev = true, hasNext = false,
                onTip = {}, onPrev = {}, onNext = {}, onAnalysis = {},
                onSolution = {}, onShow = {}, onNextPuzzle = {}, onUndoWrong = {}, onRestart = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun NavItemPreview() {
    ChessTheme {
        NavItem(icon = Icons.Filled.Lightbulb, label = "Tip", onClick = {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
internal fun PuzzleScreenPreview() {
    ChessTheme {
        // Pre-load so the static preview shows the board (LaunchedEffect doesn't run there).
        val viewModel = remember { PuzzleScreenViewModel().apply { load(1); playSetup() } }
        PuzzleScreen(puzzleId = 1, viewModel = viewModel)
    }
}
