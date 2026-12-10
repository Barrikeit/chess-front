package dev.barrikeit.chess.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Neutral grey filled button, shaded like the primary. */
@Composable
fun TertiaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: ButtonSize = ButtonSize.MEDIUM,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    BaseButton(
        text = text,
        faceColor = MainColorPalette.subtleBlock,
        shadeColor = MainColorPalette.grey4,
        contentColor = MainColorPalette.headings,
        size = size,
        enabled = enabled,
        shaded = true,
        border = null,
        leadingIcon = leadingIcon,
        onClick = onClick,
        modifier = modifier,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 320)
@Composable
internal fun TertiaryButtonPreview() {
    ChessTheme {
        TertiaryButton(
            "Tertiary",
            {},
            modifier = Modifier
                .background(MainColorPalette.background)
                .padding(16.dp)
                .fillMaxWidth(),
        )
    }
}
