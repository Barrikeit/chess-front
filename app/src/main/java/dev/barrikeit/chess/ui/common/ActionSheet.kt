package dev.barrikeit.chess.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * A bottom-anchored action menu (chess.com style): a rounded list of options with a
 * separate Cancel button below, over a dimmed scrim.
 */
@Composable
fun ActionSheet(
    onDismiss: () -> Unit,
    items: List<Pair<String, () -> Unit>>,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MainColorPalette.grey1),
                ) {
                    items.forEachIndexed { index, (text, onClick) ->
                        if (index > 0) {
                            Divider(color = MainColorPalette.grey2)
                        }
                        SheetRow(text = text, onClick = onClick)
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
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetRow(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AppTypography.heading3,
        )
    }
}

@Preview
@Composable
private fun ActionSheetPreview() {
    ActionSheet(
        onDismiss = {},
        items = listOf(
            "New game" to {},
            "Offer draw" to {},
            "Resign" to {},
            "Rotate board" to {},
        ),
    )
}
