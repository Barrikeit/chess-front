package dev.barrikeit.chess.ui.common

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext

@Composable
fun StatusBar(color: Color) {
    val context = LocalContext.current
    SideEffect {
        val activity = context as? ComponentActivity ?: return@SideEffect
        val argb = color.toArgb()
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(argb, argb),
            navigationBarStyle = SystemBarStyle.auto(argb, argb)
        )
    }
}
