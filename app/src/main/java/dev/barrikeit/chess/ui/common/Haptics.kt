package dev.barrikeit.chess.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * The app's haptic vocabulary. Each call is a named moment, so the feel of the app is tuned in
 * one place. Fire these on the same frame as the visual change they accompany, and only for
 * moments that earn it (a piece lifting, landing, a check) — never for ordinary scrolling.
 */
class Haptics(private val feedback: HapticFeedback) {
    /** A piece lifts off the board / a control is pressed down. */
    fun press() = feedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)

    /** A piece lands on its square. */
    fun land() = feedback.performHapticFeedback(HapticFeedbackType.GestureEnd)

    /** A capture: heavier than a plain move. */
    fun capture() = feedback.performHapticFeedback(HapticFeedbackType.LongPress)

    /** The move put a king in check. */
    fun check() = feedback.performHapticFeedback(HapticFeedbackType.ContextClick)

    /** The game ended decisively. */
    fun gameOver() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    /** An opponent was found for an online game. */
    fun matchFound() = feedback.performHapticFeedback(HapticFeedbackType.Confirm)

    /** An action that needs a second tap, or a drop that isn't allowed. */
    fun reject() = feedback.performHapticFeedback(HapticFeedbackType.Reject)
}

@Composable
fun rememberHaptics(): Haptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { Haptics(feedback) }
}
