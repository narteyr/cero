package com.crunchy.cero.ui.screens.username

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.CaptionText
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.components.ScreenTopBar
import com.crunchy.cero.ui.theme.BricolageGrotesque
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun UsernameScreen(
    modifier: Modifier = Modifier,
    viewModel: UsernameScreenViewModel = hiltViewModel(),
    onBack: () -> Unit = {},
    onCreateAccount: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    UsernameContent(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onUsernameChange = viewModel::onUsernameChange,
        onSelectAnimal = viewModel::selectAnimal,
        onCreateAccount = { viewModel.createAccount(onCreated = onCreateAccount) },
    )
}

@Composable
fun UsernameContent(
    state: UsernameUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onUsernameChange: (String) -> Unit = {},
    onSelectAnimal: (AvatarAnimal) -> Unit = {},
    onCreateAccount: () -> Unit = {},
) {
    val colors = CeroTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenMargin)
                .padding(top = Spacing.lg),
        ) {
            ScreenTopBar(
                title = stringResource(R.string.username_last_step),
                icon = R.drawable.ic_back,
                iconDescription = stringResource(R.string.cd_back),
                onIconClick = onBack,
            )
            Avatar(
                animal = state.animal,
                size = 96.dp,
                modifier = Modifier
                    .padding(top = 26.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.username_title),
                    style = CeroTheme.type.title.copy(fontSize = 30.sp, lineHeight = 33.sp, letterSpacing = (-0.8).sp),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.username_subtitle),
                    style = CeroTheme.type.bodySmall.copy(lineHeight = 22.sp),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 280.dp),
                )
            }
            UsernameField(
                value = state.username,
                available = state.status == UsernameStatus.Available,
                onValueChange = onUsernameChange,
                modifier = Modifier.padding(top = 28.dp),
            )
            UsernameStatusText(
                username = state.username,
                status = state.status,
                modifier = Modifier.padding(top = 10.dp, start = 22.dp, end = 22.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 30.dp)
                    .height(30.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CaptionText(stringResource(R.string.username_pick_animal))
                Text(
                    text = stringResource(R.string.username_change_later),
                    style = CeroTheme.type.secondary,
                    color = colors.textSecondary,
                )
            }
            AnimalPicker(
                selected = state.animal,
                onSelect = onSelectAnimal,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        PrimaryButton(
            text = stringResource(R.string.username_create_account),
            onClick = onCreateAccount,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.bottomBarMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        )
    }
}

@Composable
private fun UsernameField(
    value: String,
    available: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    val textStyle = CeroTheme.type.heading.copy(
        fontFamily = BricolageGrotesque,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    )
    val label = stringResource(R.string.username_field_label)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.borderStrong, CircleShape)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.username_at_prefix),
            style = textStyle.copy(letterSpacing = 0.sp),
            color = colors.textSecondary,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(colors.accent),
            textStyle = textStyle.copy(color = colors.textPrimary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = label },
        )
        if (available) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                CeroIcon(icon = R.drawable.ic_check, size = 14.dp, tint = colors.onAccent)
            }
        }
    }
}

@Composable
private fun UsernameStatusText(username: String, status: UsernameStatus, modifier: Modifier = Modifier) {
    val colors = CeroTheme.colors
    val text = when (status) {
        UsernameStatus.Available -> stringResource(R.string.username_status_available, username)
        UsernameStatus.Blank -> stringResource(R.string.error_username_blank)
        UsernameStatus.TooShort -> stringResource(R.string.error_username_too_short)
        UsernameStatus.TooLong -> stringResource(R.string.error_username_too_long)
        UsernameStatus.InvalidCharacters -> stringResource(R.string.error_username_invalid_characters)
        UsernameStatus.Taken -> stringResource(R.string.error_username_taken)
    }
    Text(
        text = text,
        style = CeroTheme.type.secondary,
        color = if (status == UsernameStatus.Available) colors.accentText else colors.textSecondary,
        modifier = modifier,
    )
}

@Composable
private fun AnimalPicker(
    selected: AvatarAnimal,
    onSelect: (AvatarAnimal) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AvatarAnimal.entries.forEach { animal ->
            AnimalOption(
                animal = animal,
                isSelected = animal == selected,
                onClick = { onSelect(animal) },
            )
        }
    }
}

@Composable
private fun AnimalOption(animal: AvatarAnimal, isSelected: Boolean, onClick: () -> Unit) {
    val ring = if (isSelected) CeroTheme.colors.textPrimary else Color.Transparent
    val label = animalLabel(animal)
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .border(2.dp, ring, CircleShape)
            .clickable(role = Role.RadioButton, onClick = withHaptic(CeroHaptic.Select, onClick))
            .semantics {
                contentDescription = label
                this.selected = isSelected
            }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Avatar(animal = animal, size = 44.dp)
    }
}

@Composable
private fun animalLabel(animal: AvatarAnimal): String = stringResource(
    when (animal) {
        AvatarAnimal.Fox -> R.string.username_animal_fox
        AvatarAnimal.Cat -> R.string.username_animal_cat
        AvatarAnimal.Bear -> R.string.username_animal_bear
        AvatarAnimal.Frog -> R.string.username_animal_frog
        AvatarAnimal.Owl -> R.string.username_animal_owl
        AvatarAnimal.Rabbit -> R.string.username_animal_rabbit
    },
)

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun UsernameDarkPreview() {
    CeroTheme(darkTheme = true) { UsernameContent(state = SampleUsernameUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun UsernameLightPreview() {
    CeroTheme(darkTheme = false) { UsernameContent(state = SampleUsernameUiState) }
}
