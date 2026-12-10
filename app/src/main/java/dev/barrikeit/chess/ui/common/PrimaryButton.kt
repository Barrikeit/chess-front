package dev.barrikeit.chess.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Filled, shaded button (the permanent 3D bottom shade lives here). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: AppAccent = AppAccent.PLAY,
    size: ButtonSize = ButtonSize.MEDIUM,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    BaseButton(
        text = text,
        faceColor = accent.face,
        shadeColor = accent.shade,
        contentColor = MainColorPalette.onAccent,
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
internal fun PrimaryButtonPreview() {
    ChessTheme {
        Column(
            modifier = Modifier
                .background(MainColorPalette.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrimaryButton(
                "Play",
                {},
                accent = AppAccent.PLAY,
                size = ButtonSize.LARGE,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                "Solve puzzles", {}, accent = AppAccent.PUZZLE, modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton(
                "Lesson", {}, accent = AppAccent.LESSON, modifier = Modifier.fillMaxWidth()
            )
            PrimaryButton("Disabled", {}, enabled = false, modifier = Modifier.fillMaxWidth())
            PrimaryButton("Small", {}, size = ButtonSize.SMALL)
        }
    }
}
