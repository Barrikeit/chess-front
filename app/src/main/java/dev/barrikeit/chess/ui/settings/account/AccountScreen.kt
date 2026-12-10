package dev.barrikeit.chess.ui.settings.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.barrikeit.chess.R
import dev.barrikeit.chess.api.user.RoleResponse
import dev.barrikeit.chess.api.user.UserResponse
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.ButtonSize
import dev.barrikeit.chess.ui.common.PrimaryButton
import dev.barrikeit.chess.ui.common.ScreenTitleBar
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.common.TertiaryButton
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/** Profile page reached from the Account row in the More tab. */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    StatusBar(color = MainColorPalette.grey3)
    val state = viewModel.uiState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background)
            .statusBarsPadding(),
    ) {
        ScreenTitleBar(title = "Account", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            when {
                state.loading -> LoadingBlock()
                state.isGuest -> GuestBlock(onSignIn = { viewModel.signOut(onSignedOut) })
                state.error != null -> ErrorBlock(message = state.error, onRetry = viewModel::load)
                state.user != null -> AccountBlock(
                    user = state.user,
                    onSignOut = { viewModel.signOut(onSignedOut) },
                )
            }
        }
    }
}

@Composable
private fun LoadingBlock() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = MainColorPalette.green)
    }
}

@Composable
private fun GuestBlock(onSignIn: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(24.dp))
        Avatar()
        Spacer(Modifier.height(16.dp))
        Text("You're playing as a guest", style = AppTypography.heading2)
        Spacer(Modifier.height(8.dp))
        Text(
            "Create an account to save your progress and play online.",
            style = AppTypography.bodyText,
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton(
            text = "Sign in or create account",
            onClick = onSignIn,
            accent = AppAccent.PLAY,
            size = ButtonSize.LARGE,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AccountBlock(user: UserResponse, onSignOut: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar()
            Spacer(Modifier.size(16.dp))
            Column {
                Text(
                    text = user.username ?: "—",
                    style = AppTypography.heading1,
                    fontWeight = FontWeight.Bold,
                )
                user.roles?.mapNotNull { it.code }?.takeIf { it.isNotEmpty() }?.let { roles ->
                    Text(text = roles.joinToString(", "), style = AppTypography.caption)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        val fullName = listOfNotNull(user.name, user.surname1, user.surname2)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { null }

        InfoRow("Name", fullName)
        InfoRow("Email", user.email)
        InfoRow("Phone", user.phone)

        Spacer(Modifier.height(32.dp))

        TertiaryButton(
            text = "Sign out",
            onClick = onSignOut,
            size = ButtonSize.LARGE,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(MainColorPalette.grey1, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(text = label, style = AppTypography.caption)
        Spacer(Modifier.height(2.dp))
        Text(text = value?.takeIf { it.isNotBlank() } ?: "—", style = AppTypography.heading3)
    }
}

@Composable
private fun ErrorBlock(message: String, onRetry: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(32.dp))
        Text(
            text = message,
            style = AppTypography.bodyText.copy(color = MainColorPalette.red),
        )
        Spacer(Modifier.height(16.dp))
        TertiaryButton(text = "Retry", onClick = onRetry, size = ButtonSize.MEDIUM)
    }
}

@Composable
private fun Avatar() {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(MainColorPalette.green),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_pawn_white),
            tint = MainColorPalette.onAccent,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
        )
    }
}

// --- Previews -------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun AccountGuestBlockPreview() {
    ChessTheme {
        Column(Modifier
            .background(MainColorPalette.background)
            .padding(16.dp)) {
            GuestBlock(onSignIn = {})
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun AccountBlockPreview() {
    ChessTheme {
        Column(Modifier
            .background(MainColorPalette.background)
            .padding(16.dp)) {
            AccountBlock(
                user = UserResponse(
                    username = "barrikeit",
                    name = "Ada",
                    surname1 = "Lovelace",
                    email = "ada@example.com",
                    roles = listOf(RoleResponse(code = "USER", name = "User")),
                ),
                onSignOut = {},
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun AccountErrorBlockPreview() {
    ChessTheme {
        Column(Modifier
            .background(MainColorPalette.background)
            .padding(16.dp)) {
            ErrorBlock(message = "Couldn't load your account.", onRetry = {})
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun AccountLoadingBlockPreview() {
    ChessTheme {
        Column(Modifier
            .background(MainColorPalette.background)
            .padding(16.dp)) {
            LoadingBlock()
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 360)
@Composable
internal fun AccountInfoRowPreview() {
    ChessTheme {
        Column(Modifier
            .background(MainColorPalette.background)
            .padding(16.dp)) {
            InfoRow(label = "Email", value = "ada@example.com")
            InfoRow(label = "Phone", value = null)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C)
@Composable
internal fun AccountAvatarPreview() {
    ChessTheme { Avatar() }
}
