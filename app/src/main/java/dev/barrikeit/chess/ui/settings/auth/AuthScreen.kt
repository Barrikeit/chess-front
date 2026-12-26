package dev.barrikeit.chess.ui.settings.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.barrikeit.chess.R
import dev.barrikeit.chess.ui.common.AppAccent
import dev.barrikeit.chess.ui.common.ButtonSize
import dev.barrikeit.chess.ui.common.LoadingSpinner
import dev.barrikeit.chess.ui.common.PrimaryButton
import dev.barrikeit.chess.ui.common.StatusBar
import dev.barrikeit.chess.ui.common.TertiaryButton
import dev.barrikeit.chess.ui.theme.AppTypography
import dev.barrikeit.chess.ui.theme.ChessTheme
import dev.barrikeit.chess.ui.theme.MainColorPalette

/**
 * Sign in / sign up landing screen. Toggles between a login and a registration form, validates
 * input against the backend rules, and calls [onAuthenticated] once a session is established.
 * An account that isn't verified yet gets the verify step ([VerifyContent]) instead of the forms.
 */
@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
) {
    StatusBar(color = MainColorPalette.darkBackground)
    val state = viewModel.uiState

    // Each screen has its own accent: green for Sign in, blue for Sign up.
    val accent = if (state.mode == AuthMode.LOGIN) AppAccent.PLAY else AppAccent.LESSON

    // If a session token is already stored, skip the form and go straight into the app.
    LaunchedEffect(Unit) {
        if (viewModel.alreadyLoggedIn) onAuthenticated()
    }

    if (state.verifying != null) {
        BackHandler { viewModel.leaveVerify() }
        VerifyContent(
            state = state,
            onCodeChange = viewModel::onCodeChange,
            onVerify = viewModel::verify,
            onResend = viewModel::resendCode,
            onLeave = viewModel::leaveVerify,
        )
        return
    }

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
            Text(
                text = stringResource(R.string.app_name),
                style = AppTypography.pageTitle,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when (state.mode) {
                    AuthMode.LOGIN -> "Welcome back"
                    AuthMode.REGISTER -> "Create your account"
                },
                style = AppTypography.bodyText,
            )
            Spacer(Modifier.height(28.dp))
            ModeToggle(
                mode = state.mode,
                onSelect = viewModel::switchMode,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
            AnimatedVisibility(visible = state.mode == AuthMode.REGISTER) {
                AuthField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Email",
                    error = state.emailError,
                    accent = accent.face,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                )
            }
            AuthField(
                value = state.username,
                onValueChange = viewModel::onUsernameChange,
                label = "Username",
                error = state.usernameError,
                accent = accent.face,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            )
            var passwordVisible by remember { mutableStateOf(false) }
            AuthField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = "Password",
                error = state.passwordError,
                accent = accent.face,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                onImeAction = { viewModel.submit(onAuthenticated) },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Filled.VisibilityOff
                            } else {
                                Icons.Filled.Visibility
                            },
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = MainColorPalette.body,
                        )
                    }
                },
            )

            // Server / transient messages.
            state.formError?.let { message ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = message,
                    style = AppTypography.descriptive.copy(color = MainColorPalette.redText),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            state.info?.let { message ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = message,
                    style = AppTypography.descriptive.copy(color = MainColorPalette.green),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                text = if (state.mode == AuthMode.LOGIN) "Sign in" else "Sign up",
                onClick = { viewModel.submit(onAuthenticated) },
                accent = accent,
                size = ButtonSize.LARGE,
                enabled = state.submitEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            val switchPrompt = if (state.mode == AuthMode.LOGIN) {
                "Don't have an account? Sign up"
            } else {
                "Already have an account? Sign in"
            }
            Text(
                text = switchPrompt,
                style = AppTypography.bodyText.copy(color = MainColorPalette.caption),
                modifier = Modifier
                    .padding(8.dp)
                    .clickable {
                        viewModel.switchMode(
                            if (state.mode == AuthMode.LOGIN) AuthMode.REGISTER else AuthMode.LOGIN,
                        )
                    },
            )
            Spacer(Modifier.height(8.dp))
            Text("or", style = AppTypography.bodyText)
            Spacer(Modifier.height(12.dp))
            TertiaryButton(
                text = "Continue as guest",
                onClick = { viewModel.continueAsGuest(onAuthenticated) },
                size = ButtonSize.MEDIUM,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.loading) {
            LoadingSpinner()
        }
    }
}

/**
 * Segmented Sign in / Sign up selector. The selected segment is tinted with its own screen
 * accent — green for Sign in, blue for Sign up — so the toggle reflects the active theme.
 */
@Composable
private fun ModeToggle(
    mode: AuthMode,
    onSelect: (AuthMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(MainColorPalette.subtleBlock, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ToggleSegment(
            label = "Sign in",
            selected = mode == AuthMode.LOGIN,
            selectedColor = AppAccent.PLAY.face,
            onClick = { onSelect(AuthMode.LOGIN) },
            modifier = Modifier.weight(1f),
        )
        ToggleSegment(
            label = "Sign up",
            selected = mode == AuthMode.REGISTER,
            selectedColor = AppAccent.LESSON.face,
            onClick = { onSelect(AuthMode.REGISTER) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ToggleSegment(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .background(
                if (selected) selectedColor else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = AppTypography.bodyHeading.copy(
                color = if (selected) MainColorPalette.onAccent else MainColorPalette.body,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    accent: Color = MainColorPalette.green,
    onImeAction: () -> Unit = {},
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            isError = error != null,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    onImeAction()
                    // Puts the keyboard away: it would cover the answer.
                    defaultKeyboardAction(ImeAction.Done)
                },
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MainColorPalette.headings,
                unfocusedTextColor = MainColorPalette.headings,
                focusedBorderColor = accent,
                unfocusedBorderColor = MainColorPalette.descriptive,
                errorBorderColor = MainColorPalette.red,
                cursorColor = accent,
                focusedLabelColor = accent,
                unfocusedLabelColor = MainColorPalette.body,
                errorLabelColor = MainColorPalette.red,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(modifier = Modifier.heightIn(min = 20.dp)) {
            if (error != null) {
                Text(
                    text = error,
                    style = AppTypography.descriptive.copy(color = MainColorPalette.redText),
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
internal fun AuthScreenLoginPreview() {
    ChessTheme {
        AuthFieldPreviewContent(AuthMode.LOGIN)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
internal fun AuthScreenRegisterPreview() {
    ChessTheme {
        AuthFieldPreviewContent(AuthMode.REGISTER)
    }
}

/** Preview-only stub that renders the toggle + fields without needing a Hilt ViewModel. */
@Composable
private fun AuthFieldPreviewContent(mode: AuthMode) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MainColorPalette.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        Text(stringResource(R.string.app_name), style = AppTypography.pageTitle)
        Spacer(Modifier.height(24.dp))
        ModeToggle(mode = mode, onSelect = {}, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        if (mode == AuthMode.REGISTER) {
            AuthField("a@b.com", {}, "Email", null, KeyboardType.Email, ImeAction.Next)
        }
        AuthField("magnus", {}, "Username", null, KeyboardType.Text, ImeAction.Next)
        AuthField("", {}, "Password", null, KeyboardType.Password, ImeAction.Done)
        Spacer(Modifier.height(16.dp))
        PrimaryButton(
            text = if (mode == AuthMode.LOGIN) "Sign in" else "Sign up",
            onClick = {},
            accent = if (mode == AuthMode.LOGIN) AppAccent.PLAY else AppAccent.LESSON,
            size = ButtonSize.LARGE,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.weight(1f))
        Text("or", style = AppTypography.bodyText)
        Spacer(Modifier.height(12.dp))
        TertiaryButton(
            "Log in as Guest", {}, size = ButtonSize.MEDIUM, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF211F1C, widthDp = 320)
@Composable
internal fun ModeTogglePreview() {
    ChessTheme {
        Column(
            modifier = Modifier
                .background(MainColorPalette.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeToggle(mode = AuthMode.LOGIN, onSelect = {}, modifier = Modifier.fillMaxWidth())
            ModeToggle(mode = AuthMode.REGISTER, onSelect = {}, modifier = Modifier.fillMaxWidth())
        }
    }
}
