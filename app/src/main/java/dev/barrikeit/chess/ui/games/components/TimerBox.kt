package dev.barrikeit.chess.ui.games.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Clock chip — dark with a clock icon while it's this player's turn, flat grey otherwise. */
@Composable
fun TimerBox(time: String, active: Boolean) {
    // The chip changes every turn; a short ease keeps the swap from flashing.
    val background by animateColorAsState(
        targetValue = if (active) MainColorPalette.darkBackground else MainColorPalette.subtleBlock,
        animationSpec = tween(150),
        label = "timerBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (active) MainColorPalette.onAccent else MainColorPalette.body,
        animationSpec = tween(150),
        label = "timerText",
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Always reserve the icon slot so the box keeps the same width with or without the icon.
        Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            if (active) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    tint = MainColorPalette.onAccent,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = time,
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun TimerBoxPreview() {
    ChessTheme {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimerBox(time = "0:15.5", active = false)
            TimerBox(time = "0:00.1", active = true)
        }
    }
}
