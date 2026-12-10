package dev.barrikeit.chess.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Outlined button: transparent face, accent border + accent label, no shade. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: AppAccent = AppAccent.PLAY,
    size: ButtonSize = ButtonSize.MEDIUM,
    enabled: Boolean = true,
) {
    BaseButton(
        text = text,
        faceColor = Color.Transparent,
        shadeColor = Color.Transparent,
        contentColor = accent.face,
        size = size,
        enabled = enabled,
        shaded = false,
        border = BorderStroke(2.dp, accent.face),
        onClick = onClick,
        modifier = modifier,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 320)
@Composable
internal fun SecondaryButtonPreview() {
    ChessTheme {
        SecondaryButton(
            "Secondary",
            {},
            accent = AppAccent.PLAY,
            modifier = Modifier
                .background(MainColorPalette.background)
                .padding(16.dp)
                .fillMaxWidth(),
        )
    }
}
