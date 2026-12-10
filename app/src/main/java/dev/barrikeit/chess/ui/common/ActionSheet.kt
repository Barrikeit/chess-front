package dev.barrikeit.chess.ui.common

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.MainColorPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * One row of an [ActionSheet].
 *
 * A [destructive] row is drawn in red. With a [confirmLabel], the first tap only arms the row
 * (its label turns into the confirmation); a second tap runs [onClick]. That keeps a slip
 * recoverable without a second dialog on top of the sheet.
 */
data class SheetItem(
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
    val confirmLabel: String? = null,
)

/** Sheet settle spring: ~0.3 s response. A flick may overshoot a little; a tap never does. */
private const val SheetStiffness = 450f
private const val SheetDampingWithMomentum = 0.8f

/** Where a flick of [velocity] px/s would come to rest (iOS' scroll-deceleration projection). */
private fun project(velocity: Float, decelerationRate: Float = 0.998f): Float =
    (velocity / 1000f) * decelerationRate / (1f - decelerationRate)

/**
 * A bottom-anchored action menu (chess.com style): a rounded list of options with a
 * separate Cancel button below, over a dimmed scrim.
 *
 * It springs up from the bottom edge, follows the finger when dragged down, and leaves the way
 * it came (down) whether it's dismissed by a tap, the back gesture, a drag or a flick. It can be
 * grabbed again mid-flight. [onDismiss] is called once it has left the screen.
 */
@Composable
fun ActionSheet(
    onDismiss: () -> Unit,
    items: List<SheetItem>,
) {
    // Back / outside taps are requests: the sheet animates out first, then calls onDismiss.
    var dismissRequests by remember { mutableIntStateOf(0) }
    Dialog(
        onDismissRequest = { dismissRequests++ },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        // The sheet draws its own scrim and motion, so switch off the window's fade and dim.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            window?.setWindowAnimations(-1)
        }
        SheetContent(onDismiss = onDismiss, dismissRequests = dismissRequests, items = items)
    }
}

@Composable
private fun SheetContent(
    onDismiss: () -> Unit,
    dismissRequests: Int,
    items: List<SheetItem>,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()

    var sheetHeight by remember { mutableFloatStateOf(0f) }
    // Distance (px) the sheet is pushed down from its resting place. Until it has been measured
    // it sits fully below the screen.
    var offset by remember { mutableFloatStateOf(0f) }
    var animation by remember { mutableStateOf<Job?>(null) }
    var leaving by remember { mutableStateOf(false) }
    var armed by remember { mutableIntStateOf(-1) }
    val bottomMarginPx = with(LocalDensity.current) { 12.dp.toPx() }

    fun settle(target: Float, velocity: Float, dampingRatio: Float, then: () -> Unit = {}) {
        animation?.cancel()
        animation = scope.launch {
            animate(
                initialValue = offset,
                targetValue = target,
                initialVelocity = velocity,
                animationSpec = spring(dampingRatio, SheetStiffness, visibilityThreshold = 0.5f),
            ) { value, _ -> offset = value }
            then()
        }
    }

    fun dismiss(velocity: Float = 0f, then: () -> Unit = {}) {
        if (leaving) return
        leaving = true
        settle(sheetHeight, velocity, Spring.DampingRatioNoBouncy) {
            then()
            onDismiss()
        }
    }

    LaunchedEffect(sheetHeight > 0f) {
        if (sheetHeight > 0f) {
            offset = sheetHeight
            settle(0f, 0f, Spring.DampingRatioNoBouncy)
        }
    }

    LaunchedEffect(dismissRequests) {
        if (dismissRequests > 0) dismiss()
    }

    val shown = if (sheetHeight > 0f) (1f - offset / sheetHeight).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f * shown))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismiss() },
            )
            .padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = if (sheetHeight > 0f) offset else 100_000f
                }
                // The sheet has to clear its own bottom margin too before it is off screen.
                .onSizeChanged { sheetHeight = it.height + bottomMarginPx }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        // Pulled up past its resting place the sheet resists, instead of stopping dead.
                        val resisted = if (delta < 0f && offset <= 0f) delta * 0.25f else delta
                        offset += resisted
                    },
                    onDragStarted = {
                        // Grabbing a sheet that's moving stops it and hands control to the finger.
                        animation?.cancel()
                        leaving = false
                    },
                    onDragStopped = { velocity ->
                        if (offset + project(velocity) > sheetHeight / 2f) {
                            dismiss(velocity)
                        } else {
                            settle(0f, velocity, SheetDampingWithMomentum)
                        }
                    },
                )
                // Taps on the sheet itself must not fall through to the scrim.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MainColorPalette.grey1),
            ) {
                items.forEachIndexed { index, item ->
                    if (index > 0) {
                        Divider(color = MainColorPalette.grey2)
                    }
                    val isArmed = armed == index
                    SheetRow(
                        text = if (isArmed) item.confirmLabel ?: item.label else item.label,
                        destructive = item.destructive || isArmed,
                        onClick = {
                            if (item.confirmLabel != null && !isArmed) {
                                armed = index
                                haptics.reject()
                            } else {
                                dismiss(then = item.onClick)
                            }
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MainColorPalette.grey1),
            ) {
                SheetRow(
                    text = stringResource(R.string.action_cancel),
                    onClick = { dismiss() },
                )
            }
        }
    }
}

@Composable
private fun SheetRow(
    text: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AppTypography.heading3.copy(
                color = if (destructive) MainColorPalette.red else MainColorPalette.headings,
            ),
        )
    }
}

@Preview
@Composable
internal fun ActionSheetPreview() {
    ActionSheet(
        onDismiss = {},
        items = listOf(
            SheetItem("New game", {}),
            SheetItem("Offer draw", {}, confirmLabel = "Tap again to agree a draw"),
            SheetItem("Resign", {}, destructive = true, confirmLabel = "Tap again to resign"),
            SheetItem("Rotate board", {}),
        ),
    )
}
