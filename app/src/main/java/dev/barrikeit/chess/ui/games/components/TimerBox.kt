package dev.barrikeit.chess.ui.games.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Clock chip — dark with a clock icon while it's this player's turn, flat grey otherwise. */
@Composable
fun TimerBox(time: String, active: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) MainColorPalette.darkBackground else MainColorPalette.subtleBlock)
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
            color = if (active) MainColorPalette.onAccent else MainColorPalette.body,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
        )
    }
}
