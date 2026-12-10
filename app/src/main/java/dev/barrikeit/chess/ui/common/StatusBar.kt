package dev.barrikeit.chess.ui.common

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext

/**
 * Colours the system bars. The clock / battery icons and the gesture pill are drawn dark on a
 * light bar and light on a dark one, so they stay readable whatever colour the screen puts
 * behind them (the in-game bar swaps between cream and green every turn).
 *
 * The navigation bar can differ from the status bar: pass [navigationBarColor] when the bottom of
 * the screen isn't the same colour as the top.
 */
@Composable
fun StatusBar(
    color: Color,
    navigationBarColor: Color = color,
) {
    val context = LocalContext.current
    SideEffect {
        val activity = context as? ComponentActivity ?: return@SideEffect
        activity.enableEdgeToEdge(
            statusBarStyle = color.toBarStyle(),
            navigationBarStyle = navigationBarColor.toBarStyle(),
        )
    }
}

private fun Color.toBarStyle(): SystemBarStyle {
    val argb = toArgb()
    return if (luminance() > 0.5f) SystemBarStyle.light(argb, argb) else SystemBarStyle.dark(argb)
}
