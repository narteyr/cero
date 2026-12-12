package com.crunchy.cero.ui.screens.auth

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.FieldErrorText
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.SegmentedPills
import com.crunchy.cero.ui.components.ceroMarkColors
import com.crunchy.cero.ui.components.drawCeroMark
import com.crunchy.cero.ui.components.riseIn
import com.crunchy.cero.ui.components.withHaptic
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

enum class AuthMode(@StringRes val label: Int, @StringRes val title: Int) {
    SignIn(R.string.auth_sign_in, R.string.auth_welcome_back),
    SignUp(R.string.auth_create_account, R.string.auth_join_title),
}

@Composable
fun AuthenticationScreen(
    modifier: Modifier,
    viewModel: AuthenticationScreenViewModel = hiltViewModel()
) {
    var mode by rememberSaveable { mutableStateOf(AuthMode.SignIn) }
    val email = rememberTextFieldState()
    val username = rememberTextFieldState()
    val password = rememberTextFieldState()
    AuthenticationContent(
        state = viewModel.authenticationUiState,
        mode = mode,
        email = email,
        username = username,
        password = password,
        modifier = modifier,
        onModeChange = {
            mode = it
            viewModel.clearMessage()
        },
        onSubmit = {
            when (mode) {
                AuthMode.SignIn -> viewModel.signIn(email.text.toString().trim(), password.text.toString())
                AuthMode.SignUp -> viewModel.signUp(email.text.toString().trim(), username.text.toString().trim(), password.text.toString())
            }
        },
    )
}

@Composable
fun AuthenticationContent(
    state: AuthenticationUiState,
    mode: AuthMode,
    email: TextFieldState,
    username: TextFieldState,
    password: TextFieldState,
    modifier: Modifier = Modifier,
    onModeChange: (AuthMode) -> Unit = {},
    onSubmit: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    val focusManager = LocalFocusManager.current
    val loading = state is AuthenticationUiState.Loading
    val ready = email.text.isNotBlank() && password.text.isNotEmpty() &&
        (mode == AuthMode.SignIn || username.text.isNotBlank())
    val submit = {
        if (ready && !loading) {
            focusManager.clearFocus()
            onSubmit()
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = 56.dp, bottom = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuthMark()
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val dir = if (targetState == AuthMode.SignUp) 1 else -1
                (slideInVertically(tween(260)) { it * dir / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutVertically(tween(200)) { -it * dir / 3 } + fadeOut(tween(140)))
            },
            label = "authTitle",
            modifier = Modifier
                .padding(top = 28.dp)
                .riseIn(delayMillis = 120L),
        ) { target ->
            Text(
                text = stringResource(target.title),
                style = CeroTheme.type.title.copy(fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.8).sp),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = stringResource(R.string.splash_tagline),
            style = CeroTheme.type.bodySmall.copy(lineHeight = 22.sp),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = Spacing.sm)
                .riseIn(delayMillis = 170L),
        )
        SegmentedPills(
            options = AuthMode.entries,
            selected = mode,
            onSelect = onModeChange,
            label = { stringResource(it.label) },
            itemPadding = 18.dp,
            modifier = Modifier
                .padding(top = 28.dp)
                .riseIn(delayMillis = 220L),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .riseIn(delayMillis = 270L),
        ) {
            AuthField(
                state = email,
                placeholder = stringResource(R.string.auth_email),
                contentType = ContentType.EmailAddress,
                keyboardType = KeyboardType.Email,
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
            )
            AnimatedVisibility(
                visible = mode == AuthMode.SignUp,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(tween(220, delayMillis = 60)),
                exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(120)),
            ) {
                AuthField(
                    state = username,
                    placeholder = stringResource(R.string.auth_username),
                    contentType = ContentType.NewUsername,
                    keyboardType = KeyboardType.Text,
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            PasswordField(
                state = password,
                contentType = if (mode == AuthMode.SignUp) ContentType.NewPassword else ContentType.Password,
                onDone = submit,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        var lastMessage by remember { mutableStateOf<AuthenticationUiState?>(null) }
        if (state is AuthenticationUiState.Error || state is AuthenticationUiState.Success) lastMessage = state
        AnimatedVisibility(
            visible = state is AuthenticationUiState.Error || state is AuthenticationUiState.Success,
            enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
        ) {
            when (val message = lastMessage) {
                is AuthenticationUiState.Error -> FieldErrorText(
                    message = stringResource(message.messageRes),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.md),
                )
                is AuthenticationUiState.Success -> Text(
                    text = stringResource(message.messageRes),
                    style = CeroTheme.type.secondary,
                    color = colors.accentText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Spacing.md),
                )
                else -> Unit
            }
        }
        AnimatedContent(
            targetState = if (loading) null else mode,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "authButton",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .riseIn(delayMillis = 320L),
        ) { target ->
            PrimaryButton(
                text = stringResource(target?.label ?: R.string.auth_working),
                onClick = submit,
                enabled = ready && target != null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AuthMark() {
    val markColors = ceroMarkColors()
    val ring = remember { Animatable(0f) }
    val piece = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        ring.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        piece.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }
    Canvas(
        Modifier
            .size(72.dp)
            .riseIn(),
    ) {
        drawCeroMark(markColors, ringProgress = ring.value, pieceProgress = piece.value)
    }
}

@Composable
private fun rememberFieldChrome(focused: Boolean): Triple<Color, Dp, Color> {
    val colors = CeroTheme.colors
    val focusColor = if (colors.isDark) colors.accent else colors.textPrimary
    val border by animateColorAsState(if (focused) focusColor else colors.borderStrong, tween(180), label = "authBorder")
    val width by animateDpAsState(if (focused) 1.5.dp else 1.dp, tween(180), label = "authBorderWidth")
    val fill by animateColorAsState(
        if (focused && !colors.isDark) colors.raisedSurface else colors.surface,
        tween(180),
        label = "authFill",
    )
    return Triple(border, width, fill)
}

@Composable
private fun AuthField(
    state: TextFieldState,
    placeholder: String,
    contentType: ContentType,
    keyboardType: KeyboardType,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val (border, width, fill) = rememberFieldChrome(focused)
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(colors.accent),
        textStyle = CeroTheme.type.body.copy(color = colors.textPrimary),
        interactionSource = source,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next,
        ),
        onKeyboardAction = { onNext() },
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                this.contentType = contentType
                contentDescription = placeholder
            },
        decorator = { inner ->
            FieldShell(border = border, width = width, fill = fill) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) {
                        Text(text = placeholder, style = CeroTheme.type.body, color = colors.textMuted)
                    }
                    inner()
                }
            }
        },
    )
}

@Composable
private fun PasswordField(
    state: TextFieldState,
    contentType: ContentType,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val (border, width, fill) = rememberFieldChrome(focused)
    var visible by rememberSaveable { mutableStateOf(false) }
    val placeholder = stringResource(R.string.auth_password)
    BasicSecureTextField(
        state = state,
        cursorBrush = SolidColor(colors.accent),
        textStyle = CeroTheme.type.body.copy(color = colors.textPrimary),
        interactionSource = source,
        textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        onKeyboardAction = { onDone() },
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                this.contentType = contentType
                contentDescription = placeholder
            },
        decorator = { inner ->
            FieldShell(border = border, width = width, fill = fill) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) {
                        Text(text = placeholder, style = CeroTheme.type.body, color = colors.textMuted)
                    }
                    inner()
                }
                val toggleLabel = stringResource(if (visible) R.string.auth_cd_hide_password else R.string.auth_cd_show_password)
                AnimatedContent(
                    targetState = visible,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                    label = "passwordToggle",
                ) { shown ->
                    Text(
                        text = stringResource(if (shown) R.string.auth_hide else R.string.auth_show),
                        style = CeroTheme.type.secondary.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textSecondary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = withHaptic(CeroHaptic.Select) { visible = !visible })
                            .semantics { contentDescription = toggleLabel }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun FieldShell(
    border: Color,
    width: Dp,
    fill: Color,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(fill)
            .border(width, border, CircleShape)
            .padding(start = 22.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun AuthenticationDarkPreview() {
    CeroTheme(darkTheme = true) {
        AuthenticationContent(
            state = AuthenticationUiState.Init,
            mode = AuthMode.SignUp,
            email = TextFieldState("ama@example.com"),
            username = TextFieldState(),
            password = TextFieldState(),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4F5F1, widthDp = 390, heightDp = 844)
@Composable
private fun AuthenticationLightPreview() {
    CeroTheme(darkTheme = false) {
        AuthenticationContent(
            state = AuthenticationUiState.Init,
            mode = AuthMode.SignIn,
            email = TextFieldState(),
            username = TextFieldState(),
            password = TextFieldState(),
        )
    }
}
