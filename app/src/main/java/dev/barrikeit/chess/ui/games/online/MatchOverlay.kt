package dev.barrikeit.chess.ui.games.online

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.domain.model.pieces.Side
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.PrimaryButton
import dev.barrikeit.chess.ui.common.TertiaryButton
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlinx.coroutines.delay

/*
 * The overlay that sits over the game screen while an online game is being set up.
 *
 *   SEARCHING  your tile on the left, an empty slot on the right with ripples going out of it
 *   FOUND      the slot resolves into the opponent; the two tiles take their colours; "VS" appears
 *   FAILED     the stage gives way to the reason and a way to try again
 *
 * It is one layout, not three: only what changes moves, so the eye follows the slot from "looking"
 * to "found". The board stays underneath, blurred and dimmed, and is revealed when the overlay
 * leaves. Everything animates opacity and transform; the ripples draw on the canvas, so nothing
 * here causes a layout pass while it plays.
 */

private val TileSize = 84.dp
private val TileShape = RoundedCornerShape(20.dp)
// Short enough that the rings stay on screen around the right-hand slot.
private val RippleReach = 84.dp
private val CardShape = RoundedCornerShape(28.dp)
private val Scrim = MainColorPalette.darkBackground

/** Strong ease-out: quick to answer, long to settle. */
private val EaseOutQuint = Easing { x -> 1f - Math.pow((1f - x).toDouble(), 5.0).toFloat() }

/** Match-overlay timing, in one place. */
private object Motion {
    const val Enter = 300
    const val Exit = 260
    const val RippleCycle = 2400
    const val SweepCycle = 1600
    const val Reveal = 420
}

/**
 * [visible] fades the whole overlay in and out (the screen below is revealed as it goes).
 * [phase] picks what the stage shows; [me] / [opponent] are usernames and [mySide] the colour
 * assigned to the local player, known once the match is found.
 */
@Composable
fun MatchOverlay(
    visible: Boolean,
    phase: OnlinePhase,
    me: String?,
    opponent: String?,
    mySide: Side?,
    timeControl: String,
    failure: String?,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Starts hidden so the first frame animates in, instead of just being there.
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = fadeIn(tween(Motion.Enter)),
        exit = fadeOut(tween(Motion.Exit, easing = EaseOutQuint)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Scrim.copy(alpha = 0.78f))
                // The board underneath must not take taps while the overlay is up.
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            // The stage settles slightly on the way out, as if the board were coming forward.
            val leaving = !visible
            val stageScale by animateFloatAsState(
                targetValue = if (leaving) 0.96f else 1f,
                animationSpec = tween(Motion.Exit, easing = EaseOutQuint),
                label = "stageScale",
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp)
                    .scale(stageScale),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AnimatedContent(
                    targetState = phase == OnlinePhase.FAILED,
                    modifier = Modifier.fillMaxWidth(),
                    transitionSpec = { fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
                    label = "stageOrFailure",
                ) { failed ->
                    if (failed) {
                        FailureStage(failure.orEmpty(), onRetry, onCancel)
                    } else {
                        MatchStage(phase, me, opponent, mySide, timeControl)
                    }
                }
            }

            // Cancelling is available for as long as the game hasn't started.
            AnimatedVisibility(
                visible = phase == OnlinePhase.SEARCHING,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                enter = fadeIn(tween(Motion.Enter)),
                exit = fadeOut(tween(120)),
            ) {
                TertiaryButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------

/** The two tiles, the VS between them and the words below. */
@Composable
private fun MatchStage(
    phase: OnlinePhase,
    me: String?,
    opponent: String?,
    mySide: Side?,
    timeControl: String,
) {
    val found = phase != OnlinePhase.SEARCHING
    // AnimatedContent stacks its children, so the stage has to be one column of its own.
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The two players sit on a frosted card: a lighter surface than the scrim, with a hairline
        // along its edge where the light catches it. The rings of the slot spill out of it.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.05f), CardShape)
                .border(1.dp, Color.White.copy(alpha = 0.08f), CardShape)
                .padding(horizontal = 12.dp, vertical = 24.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.Center,
        ) {
            Contender(
                name = me ?: stringResource(R.string.match_you),
                side = mySide.takeIf { found },
                revealed = true,
                revealDelay = 0,
            )
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(TileSize),
                contentAlignment = Alignment.Center,
            ) {
                val vs by animateFloatAsState(
                    targetValue = if (found) 1f else 0f,
                    animationSpec = tween(Motion.Reveal, delayMillis = if (found) 160 else 0, easing = EaseOutQuint),
                    label = "vs",
                )
                Text(
                    text = stringResource(R.string.match_versus),
                    style = AppTypography.heading3.copy(color = MainColorPalette.subheadings),
                    modifier = Modifier
                        .alpha(vs)
                        .scale(0.85f + 0.15f * vs),
                )
            }
            // The slot ripples while it is empty; once filled it takes its colour from ours.
            Contender(
                name = opponent,
                side = mySide?.opposite().takeIf { found },
                revealed = found,
                revealDelay = 90,
                searching = !found,
            )
        }

        Spacer(Modifier.height(32.dp))

        AnimatedContent(
            targetState = found,
            transitionSpec = {
                (fadeIn(tween(240, delayMillis = 80)) + slideInVertically(tween(280, easing = EaseOutQuint)) { it / 4 }) togetherWith
                        (fadeOut(tween(100)) + slideOutVertically(tween(160)) { -it / 4 })
            },
            label = "title",
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        ) { isFound ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(if (isFound) R.string.match_found else R.string.match_searching),
                    style = AppTypography.heading1,
                    color = if (isFound) MainColorPalette.green else MainColorPalette.headings,
                    textAlign = TextAlign.Center,
                )
                if (!isFound) {
                    Spacer(Modifier.height(4.dp))
                    SearchTimer()
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoChip(Icons.Filled.Schedule, timeControlLabel(timeControl))
            InfoChip(Icons.Filled.Star, stringResource(R.string.match_rated))
        }
    }
}

/** A small capsule with an icon: one fact about the game being set up. */
@Composable
private fun InfoChip(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MainColorPalette.subheadings,
            modifier = Modifier.size(15.dp),
        )
        Text(text = text, style = AppTypography.bodyHeading.copy(color = MainColorPalette.subheadings))
    }
}

/** How long the search has taken. Tabular figures, so the digits don't jitter as they change. */
@Composable
private fun SearchTimer() {
    val seconds by produceState(0) {
        while (true) {
            delay(1000)
            value++
        }
    }
    Text(
        text = "%d:%02d".format(seconds / 60, seconds % 60),
        style = AppTypography.heading3.copy(color = MainColorPalette.body, fontFeatureSettings = "tnum"),
        textAlign = TextAlign.Center,
    )
}

/**
 * One player: a tile with the name under it. [searching] draws the ripples and a question mark in
 * place of the person; [revealed] flips the tile to the person, which springs in from slightly
 * smaller. [side] colours the tile like the pieces it will play.
 */
@Composable
private fun Contender(
    name: String?,
    side: Side?,
    revealed: Boolean,
    revealDelay: Int,
    searching: Boolean = false,
) {
    Column(
        modifier = Modifier.width(100.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(TileSize)
                .ripples(active = searching),
            contentAlignment = Alignment.Center,
        ) {
            val face by animateColorAsState(
                targetValue = when {
                    !revealed -> MainColorPalette.subtleBlock
                    side == Side.WHITE -> MainColorPalette.whiteBackground
                    side == Side.BLACK -> MainColorPalette.darkBackground
                    else -> MainColorPalette.green
                },
                animationSpec = tween(320),
                label = "tileFace",
            )
            // A person arrives with a little give; a waiting slot just sits there.
            val arrival by animateFloatAsState(
                targetValue = if (revealed) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "arrival",
            )
            val waiting = rememberInfiniteTransition(label = "waiting").animateFloat(
                initialValue = 0.55f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "waitingPulse",
            )
            Box(
                modifier = Modifier
                    .size(TileSize)
                    .graphicsLayer {
                        val s = 0.9f + 0.1f * arrival
                        scaleX = s
                        scaleY = s
                    }
                    .clip(TileShape)
                    .background(face)
                    .border(1.dp, Color.White.copy(alpha = if (side == Side.BLACK) 0.14f else 0.06f), TileShape),
                contentAlignment = Alignment.Center,
            ) {
                if (!revealed) {
                    Text(
                        text = "?",
                        style = AppTypography.pageTitle.copy(color = MainColorPalette.disabled),
                        modifier = Modifier.graphicsLayer { alpha = waiting.value },
                    )
                } else {
                    Text(
                        text = initialOf(name),
                        color = if (side == Side.WHITE) MainColorPalette.darkBackground else Color.White,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.graphicsLayer { alpha = arrival },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Name and colour fade in one after the other, the opponent's a beat after ours.
        val nameAlpha by animateFloatAsState(
            targetValue = if (revealed && name != null) 1f else 0f,
            animationSpec = tween(Motion.Reveal, delayMillis = if (revealed) revealDelay + 120 else 0, easing = EaseOutQuint),
            label = "nameAlpha",
        )
        Text(
            text = name ?: "",
            style = AppTypography.bodyHeading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.alpha(nameAlpha),
        )
        Text(
            text = when (side) {
                Side.WHITE -> stringResource(R.string.match_plays_white)
                Side.BLACK -> stringResource(R.string.match_plays_black)
                null -> ""
            },
            style = AppTypography.descriptive,
            modifier = Modifier.alpha(nameAlpha),
        )
    }
}

/**
 * Three rings that grow out of the element and fade as they go, a third of a cycle apart, so one
 * is always leaving as the next is born. Drawn behind it, so the tile itself stays still.
 */
@Composable
private fun Modifier.ripples(active: Boolean): Modifier {
    // Found: the rings that are out finish fading with the slot instead of vanishing.
    val intensity by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(220),
        label = "rippleIntensity",
    )
    val transition = rememberInfiniteTransition(label = "ripples")
    val clock = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.RippleCycle, easing = LinearEasing)),
        label = "rippleClock",
    )
    val sweep = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.SweepCycle, easing = LinearEasing)),
        label = "sweepClock",
    )
    val color = MainColorPalette.green
    return drawBehind {
        if (intensity == 0f) return@drawBehind
        val centre = Offset(size.width / 2f, size.height / 2f)
        val start = size.minDimension / 2f
        val reach = RippleReach.toPx()
        // A short comet tail circling the slot: a head and a fading trail of small arcs.
        val sweepRadius = start + 8.dp.toPx()
        val head = sweep.value * 360f
        repeat(10) { step ->
            drawArc(
                color = color.copy(alpha = 0.9f * intensity * (1f - step / 10f)),
                startAngle = head - step * 7f,
                sweepAngle = 8f,
                useCenter = false,
                topLeft = Offset(centre.x - sweepRadius, centre.y - sweepRadius),
                size = androidx.compose.ui.geometry.Size(sweepRadius * 2, sweepRadius * 2),
                style = Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
        repeat(2) { ring ->
            val phase = (clock.value + ring / 2f) % 1f
            val eased = EaseOutQuint.transform(phase)
            val radius = start + (reach - start) * eased
            val fade = (1f - phase) * (1f - phase) * intensity
            drawCircle(color = color.copy(alpha = 0.10f * fade), radius = radius, center = centre)
            drawCircle(
                color = color.copy(alpha = 0.55f * fade),
                radius = radius,
                center = centre,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------

@Composable
private fun FailureStage(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive },
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MainColorPalette.red.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MainColorPalette.redText,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.match_failed),
            style = AppTypography.heading1,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(text = message, style = AppTypography.bodyText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        PrimaryButton(
            text = stringResource(R.string.action_retry),
            onClick = onRetry,
            accent = AppAccent.PLAY,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        TertiaryButton(
            text = stringResource(R.string.action_back),
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** `600+0` -> "10 min", `180+2` -> "3+2". */
internal fun timeControlLabel(timeControl: String): String {
    val parts = timeControl.split('+')
    val base = parts.getOrNull(0)?.toIntOrNull() ?: return timeControl
    val increment = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return when {
        increment > 0 -> "${base / 60}+$increment"
        base % 60 == 0 -> "${base / 60} min"
        else -> "$base s"
    }
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, widthDp = 360, heightDp = 700, backgroundColor = 0xFF211F1C)
@Composable
internal fun MatchOverlaySearchingPreview() {
    ChessTheme {
        MatchOverlay(true, OnlinePhase.SEARCHING, "barrikeit", null, null, "600+0", null, {}, {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 700, backgroundColor = 0xFF211F1C)
@Composable
internal fun MatchOverlayFoundPreview() {
    ChessTheme {
        MatchOverlay(true, OnlinePhase.FOUND, "barrikeit", "baranmorningstar", Side.WHITE, "600+0", null, {}, {})
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 700, backgroundColor = 0xFF211F1C)
@Composable
internal fun MatchOverlayFailedPreview() {
    ChessTheme {
        MatchOverlay(
            true, OnlinePhase.FAILED, null, null, null, "600+0",
            "Can't reach the game server. Check your connection.", {}, {},
        )
    }
}
