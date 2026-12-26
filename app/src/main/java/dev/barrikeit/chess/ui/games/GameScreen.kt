package dev.barrikeit.chess.ui.games

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.barrikeit.chess.R
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.common.ActionSheet
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.PrimaryButton
import dev.barrikeit.chess.ui.common.SecondaryButton
import dev.barrikeit.chess.ui.common.SheetItem
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.common.TertiaryButton
import dev.barrikeit.chess.ui.common.rememberHaptics
import dev.barrikeit.chess.ui.games.components.ActionItem
import dev.barrikeit.chess.ui.games.components.Board
import dev.barrikeit.chess.ui.games.components.GameMoveRow
import dev.barrikeit.chess.ui.games.components.GameTopBar
import dev.barrikeit.chess.ui.games.online.ClockSnapshot
import dev.barrikeit.chess.ui.games.online.LOW_TIME_MILLIS
import dev.barrikeit.chess.ui.games.online.MatchOverlay
import dev.barrikeit.chess.ui.games.online.OnlineGameUiState
import dev.barrikeit.chess.ui.games.online.OnlineGameViewModel
import dev.barrikeit.chess.ui.games.online.OnlineOutcome
import dev.barrikeit.chess.ui.games.online.OnlinePhase
import dev.barrikeit.chess.ui.games.online.PlayerTag
import dev.barrikeit.chess.ui.games.states.GameState
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.BoardColorPalette
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlinx.coroutines.delay

/**
 * A game against another person over the network. It opens on the match overlay: the server
 * pairs us with someone, the overlay introduces the two players, and the board underneath takes
 * over. From then on the server's engine decides everything; this screen shows what it says.
 */
@Composable
fun GameScreen(
    viewModel: OnlineGameViewModel = hiltViewModel(),
    transitionSettled: Boolean = true,
    onBack: () -> Unit = {},
) {
    // Neutral grey while the screen slides in or out, like the screens around it.
    val statusBarColor by animateColorAsState(
        targetValue = if (transitionSettled) BoardColorPalette.background else MainColorPalette.grey3,
        animationSpec = if (transitionSettled) tween(250) else snap(),
        label = "statusBar",
    )
    StatusBar(color = statusBarColor)

    val ui = viewModel.ui
    val gameScreenState = viewModel.state.value
    val gameController = viewModel.gameController
    val haptics = rememberHaptics()

    var userFlipped by rememberSaveable { mutableStateOf(false) }
    var confirmingResign by rememberSaveable { mutableStateOf(false) }
    var confirmingDraw by rememberSaveable { mutableStateOf(false) }
    var confirmingLeave by rememberSaveable { mutableStateOf(false) }

    // Black plays from the bottom of the board too: flip it for them, then let them flip it back.
    val isFlipped = (ui.mySide == Side.BLACK) != userFlipped

    // Backing out of a game under way means giving it up, so that asks first.
    val leave = {
        viewModel.leave()
        onBack()
    }
    // The game goes on without us: Home offers "Resume game" until it is over.
    val leaveKeepingGame = {
        viewModel.pause()
        onBack()
    }
    val requestLeave = { if (ui.inGame) confirmingLeave = true else leave() }
    BackHandler(onBack = requestLeave)

    LaunchedEffect(ui.phase) { if (ui.phase == OnlinePhase.FOUND) haptics.matchFound() }
    LaunchedEffect(ui.outcome) { if (ui.outcome?.won != false && ui.outcome != null) haptics.gameOver() }

    val overlayVisible = ui.phase != OnlinePhase.PLAYING
    // The board stays in view behind the overlay, softened; it sharpens as the overlay leaves.
    val blur by animateDpAsState(
        targetValue = if (overlayVisible) 14.dp else 0.dp,
        animationSpec = tween(if (overlayVisible) 300 else 260),
        label = "boardBlur",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.blur(blur),
            containerColor = BoardColorPalette.background,
            topBar = { GameTopBar(onBack = requestLeave) },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .animateContentSize(spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)),
                ) {
                    GameMoveRow(
                        gameScreenState = gameScreenState,
                        onStepBack = { gameController.stepBackward() },
                        onStepForward = { gameController.stepForward() },
                        onMoveSelected = { gameController.goToMove(it) },
                    )
                    val outcome = ui.outcome
                    val opponentOffer = ui.drawOfferedBy != null && ui.drawOfferedBy == ui.mySide?.opposite()
                    AnimatedContent(
                        targetState = if (outcome != null) BottomMode.RESULT else BottomMode.ACTIONS,
                        transitionSpec = {
                            (fadeIn(tween(220, delayMillis = 60)) + slideInVertically(tween(260)) { it / 4 }) togetherWith
                                    fadeOut(tween(100))
                        },
                        label = "bottomMode",
                    ) { mode ->
                        if (mode == BottomMode.RESULT && outcome != null) {
                            ResultPanel(
                                ui = ui,
                                outcome = outcome,
                                onRematch = { viewModel.rematch() },
                                onNewOpponent = { viewModel.startSearch() },
                            )
                        } else {
                            Column {
                                AnimatedVisibility(
                                    visible = opponentOffer,
                                    enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 },
                                    exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
                                ) {
                                    DrawOfferBar(
                                        opponent = ui.opponent.orEmpty(),
                                        onAccept = { viewModel.acceptDraw() },
                                        onDecline = { viewModel.declineDraw() },
                                    )
                                }
                                OnlineActionBar(
                                    drawOffered = ui.drawOfferedBy != null && ui.drawOfferedBy == ui.mySide,
                                    enabled = ui.inGame,
                                    onResign = { confirmingResign = true },
                                    onDraw = { confirmingDraw = true },
                                    onFlip = { userFlipped = !userFlipped },
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val opponentName = ui.opponent ?: stringResource(R.string.online_opponent)
                val myName = ui.me ?: stringResource(R.string.match_you)
                val nameOf = { side: Side -> if (side == ui.mySide) myName else if (ui.mySide == null && side == Side.WHITE) myName else opponentName }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Spacer(Modifier.weight(1f))
                    // The strip above the board belongs to whoever's pieces start at the top.
                    val topSide = if (isFlipped) Side.WHITE else Side.BLACK
                    OnlinePlayerStrip(
                        name = nameOf(topSide),
                        side = topSide,
                        isMe = ui.mySide == topSide,
                        clock = ui.clock,
                        gameState = gameScreenState.gameState,
                    )
                    Board(
                        gameScreenState = gameScreenState,
                        gameController = gameController,
                        isFlipped = isFlipped,
                    )
                    OnlinePlayerStrip(
                        name = nameOf(topSide.opposite()),
                        side = topSide.opposite(),
                        isMe = ui.mySide == topSide.opposite(),
                        clock = ui.clock,
                        gameState = gameScreenState.gameState,
                    )
                    Spacer(Modifier.weight(1f))
                }

                // Something went wrong, or the connection is coming back.
                val banner = ui.notice ?: if (ui.reconnecting) stringResource(R.string.online_reconnecting) else null
                AnimatedVisibility(
                    visible = banner != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { -it },
                    exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it },
                ) {
                    Text(
                        text = banner.orEmpty(),
                        style = AppTypography.bodyHeading.copy(color = MainColorPalette.onAccent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MainColorPalette.red)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            ManagedPromotionDialog(gameScreenState = gameScreenState, gameController = gameController)
        }

        MatchOverlay(
            visible = overlayVisible,
            phase = ui.phase,
            me = ui.me,
            opponent = ui.opponent,
            mySide = ui.mySide,
            timeControl = ui.timeControl,
            failure = ui.failure,
            onCancel = leave,
            onRetry = { viewModel.startSearch() },
        )
    }

    if (confirmingResign) {
        ResignSheet(
            onResign = { viewModel.resign() },
            onDismiss = { confirmingResign = false },
        )
    }
    if (confirmingDraw) {
        DrawSheet(
            onOffer = { viewModel.offerDraw() },
            onDismiss = { confirmingDraw = false },
        )
    }
    if (confirmingLeave) {
        LeaveSheet(
            onLeave = leave,
            onKeep = leaveKeepingGame,
            onDismiss = { confirmingLeave = false },
        )
    }
}

private enum class BottomMode { ACTIONS, RESULT }

// ---------------------------------------------------------------------------------------
// Players and clocks

/**
 * A player's strip with a clock that counts down by itself between the server's updates. Only the
 * side whose clock is running ticks (10 times a second), so only that strip redraws.
 */
@Composable
private fun OnlinePlayerStrip(
    name: String,
    side: Side,
    isMe: Boolean,
    clock: ClockSnapshot?,
    gameState: GameState,
) {
    val running = clock?.running == side
    val now by produceState(SystemClock.elapsedRealtime(), running) {
        while (running) {
            value = SystemClock.elapsedRealtime()
            delay(100)
        }
    }
    val remaining = clock?.remaining(side, now)
    PlayerTag(
        name = name,
        side = side,
        isMe = isMe,
        active = running,
        clockText = remaining?.let(::formatClock) ?: "--:--",
        lowTime = running && remaining != null && remaining < LOW_TIME_MILLIS,
        gameState = gameState,
    )
}

/** `9:05`, and tenths of a second once under 20 s: `0:07.4`. */
internal fun formatClock(millis: Long): String {
    val total = (millis / 1000).toInt()
    val minutes = total / 60
    val seconds = total % 60
    return if (millis < 20_000) "%d:%02d.%d".format(minutes, seconds, (millis % 1000) / 100)
    else "%d:%02d".format(minutes, seconds)
}

// ---------------------------------------------------------------------------------------
// Bottom bar

@Composable
private fun OnlineActionBar(
    drawOffered: Boolean,
    enabled: Boolean,
    onResign: () -> Unit,
    onDraw: () -> Unit,
    onFlip: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BoardColorPalette.background)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        ActionItem(
            painter = rememberVectorPainter(Icons.Filled.Flag),
            label = stringResource(R.string.game_resignation),
            onClick = { if (enabled) onResign() },
        )
        ActionItem(
            painter = rememberVectorPainter(Icons.Filled.Handshake),
            label = stringResource(if (drawOffered) R.string.online_draw_offered_short else R.string.online_draw_short),
            onClick = { if (enabled && !drawOffered) onDraw() },
        )
        ActionItem(
            painter = rememberVectorPainter(Icons.Filled.SwapVert),
            label = stringResource(R.string.game_rotate_board),
            onClick = onFlip,
        )
    }
}

@Composable
private fun DrawOfferBar(
    opponent: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MainColorPalette.subtleBlock)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.online_draw_offered, opponent),
            style = AppTypography.bodyHeading,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = stringResource(R.string.online_draw_decline),
            onClick = onDecline,
            accent = AppAccent.NEUTRAL,
        )
        Spacer(Modifier.width(8.dp))
        PrimaryButton(
            text = stringResource(R.string.online_draw_accept),
            onClick = onAccept,
        )
    }
}

/** How it ended, what it did to the rating, and the two things to do next. */
@Composable
private fun ResultPanel(
    ui: OnlineGameUiState,
    outcome: OnlineOutcome,
    onRematch: () -> Unit,
    onNewOpponent: () -> Unit,
) {
    val headline = when (outcome.won) {
        true -> stringResource(R.string.online_you_won)
        false -> stringResource(R.string.online_you_lost)
        null -> stringResource(R.string.online_draw)
    }
    val tint = when (outcome.won) {
        true -> MainColorPalette.green
        false -> MainColorPalette.redText
        null -> MainColorPalette.subheadings
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BoardColorPalette.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = headline, style = AppTypography.heading1.copy(color = tint))
        if (outcome.reason.isNotBlank()) {
            Text(text = outcome.reason, style = AppTypography.descriptive, textAlign = TextAlign.Center)
        }
        if (outcome.ratingBefore != null && outcome.ratingAfter != null) {
            val delta = outcome.ratingAfter - outcome.ratingBefore
            Text(
                text = "${outcome.ratingAfter}  (${if (delta >= 0) "+" else ""}$delta)",
                style = AppTypography.bodyHeading,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val offered = ui.rematchOfferedBy
            PrimaryButton(
                text = when {
                    offered != null -> stringResource(R.string.online_rematch_accept)
                    ui.rematchRequested -> stringResource(R.string.online_rematch_waiting, ui.opponent.orEmpty())
                    else -> stringResource(R.string.online_rematch)
                },
                onClick = onRematch,
                enabled = offered != null || !ui.rematchRequested,
                modifier = Modifier.weight(1f),
            )
            TertiaryButton(
                text = stringResource(R.string.online_new_opponent),
                onClick = onNewOpponent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------
// Sheets

@Composable
private fun DrawSheet(onOffer: () -> Unit, onDismiss: () -> Unit) {
    ActionSheet(
        onDismiss = onDismiss,
        items = listOf(
            SheetItem(
                label = stringResource(R.string.game_draw),
                onClick = onOffer,
            ),
        ),
    )
}

@Composable
private fun LeaveSheet(onLeave: () -> Unit, onKeep: () -> Unit, onDismiss: () -> Unit) {
    ActionSheet(
        onDismiss = onDismiss,
        items = listOf(
            SheetItem(
                label = stringResource(R.string.online_leave_keep),
                onClick = onKeep,
            ),
            SheetItem(
                label = stringResource(R.string.online_leave_confirm),
                destructive = true,
                onClick = onLeave,
            ),
        ),
    )
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun ResultPanelPreview() {
    ChessTheme {
        ResultPanel(
            ui = OnlineGameUiState(opponent = "baranmorningstar"),
            outcome = OnlineOutcome(true, "barrikeit won by checkmate", 1500, 1520),
            onRematch = {},
            onNewOpponent = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun DrawOfferBarPreview() {
    ChessTheme { DrawOfferBar(opponent = "baranmorningstar", onAccept = {}, onDecline = {}) }
}
