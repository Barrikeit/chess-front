package dev.barrikeit.chess.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * A round account button for the start of a title bar. Shows the app pawn over an accent
 * circle as a stand-in avatar until real profile images exist.
 */
@Composable
fun ProfileAvatar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = MainColorPalette.green,
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_pawn_white),
            tint = MainColorPalette.onAccent,
            contentDescription = "Account",
            modifier = Modifier.size(22.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun ProfileAvatarPreview() {
    ChessTheme {
        ProfileAvatar(onClick = {}, background = MainColorPalette.green)
    }
}
