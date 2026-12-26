package dev.barrikeit.chess.ui.settings.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.ButtonSize
import dev.barrikeit.chess.ui.common.LoadingSpinner
import dev.barrikeit.chess.ui.common.PrimaryButton
import dev.barrikeit.chess.ui.common.TertiaryButton
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** The verify step: the 6-digit code emailed to a new account. Part of the sign up side, so blue. */
@Composable
internal fun VerifyContent(
    state: AuthUiState,
    onCodeChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onLeave: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))
            Icon(
                painter = painterResource(id = R.drawable.ic_king_white),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(72.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(text = "Verify your email", style = AppTypography.pageTitle)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Enter the 6-digit code from the email we sent to ${state.verifying}. " +
                        "It works for 15 minutes.",
                style = AppTypography.bodyText,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            AuthField(
                value = state.code,
                onValueChange = onCodeChange,
                label = "Code",
                error = null,
                accent = AppAccent.LESSON.face,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onImeAction = onVerify,
            )
            state.formError?.let { message ->
                Text(
                    text = message,
                    style = AppTypography.descriptive.copy(color = MainColorPalette.redText),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            state.info?.let { message ->
                Text(
                    text = message,
                    style = AppTypography.descriptive.copy(color = MainColorPalette.green),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = "Verify",
                onClick = onVerify,
                accent = AppAccent.LESSON,
                size = ButtonSize.LARGE,
                enabled = state.verifyEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            TertiaryButton(
                text = if (state.resendWait > 0) {
                    "Send a new code (${state.resendWait} s)"
                } else {
                    "Send a new code"
                },
                onClick = onResend,
                size = ButtonSize.MEDIUM,
                enabled = state.resendEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Back to sign in",
                style = AppTypography.bodyText.copy(color = MainColorPalette.caption),
                modifier = Modifier
                    .clickable(onClick = onLeave)
                    .padding(8.dp),
            )
        }

        if (state.loading) {
            LoadingSpinner()
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
internal fun VerifyContentPreview() {
    ChessTheme {
        VerifyContent(
            state = AuthUiState(verifying = "magnus", code = "123", resendWait = 42),
            onCodeChange = {},
            onVerify = {},
            onResend = {},
            onLeave = {},
        )
    }
}
