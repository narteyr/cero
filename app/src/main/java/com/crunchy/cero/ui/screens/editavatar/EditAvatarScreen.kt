package com.crunchy.cero.ui.screens.editavatar

import com.crunchy.cero.ui.components.CeroHaptic
import com.crunchy.cero.ui.components.withHaptic
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crunchy.cero.R
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import com.crunchy.cero.ui.components.AvatarBackground
import com.crunchy.cero.ui.components.Avatar
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.AvatarFace
import com.crunchy.cero.ui.components.CaptionText
import com.crunchy.cero.ui.components.CeroIcon
import com.crunchy.cero.ui.components.CircleIconButton
import com.crunchy.cero.ui.components.PrimaryButton
import com.crunchy.cero.ui.theme.CeroTheme
import com.crunchy.cero.ui.theme.Sizes
import com.crunchy.cero.ui.theme.Spacing

@Composable
fun EditAvatarScreen(
    modifier: Modifier = Modifier,
    viewModel: EditAvatarScreenViewModel = hiltViewModel(),
    onClose: () -> Unit = {},
    onSave: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri?.let(Uri::parse)
        pendingCameraUri = null
        if (saved && uri != null) viewModel.onPhotoPicked(uri)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }
    val currentOnSave by rememberUpdatedState(onSave)
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) currentOnSave()
    }
    EditAvatarContent(
        state = state,
        modifier = modifier,
        onClose = onClose,
        onSelectAnimal = viewModel::selectAnimal,
        onSelectBackground = viewModel::selectBackground,
        onTakePhoto = {
            val uri = viewModel.newCameraUri()
            pendingCameraUri = uri.toString()
            cameraLauncher.launch(uri)
        },
        onUpload = {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onSave = viewModel::save,
    )
}

@Composable
fun EditAvatarContent(
    state: EditAvatarUiState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onSelectAnimal: (AvatarAnimal) -> Unit = {},
    onSelectBackground: (AvatarBackground) -> Unit = {},
    onTakePhoto: () -> Unit = {},
    onUpload: () -> Unit = {},
    onSave: () -> Unit = {},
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
            EditAvatarTopBar(onClose = onClose)
            AvatarPreview(
                state = state,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 18.dp),
            )
            SectionLabel(stringResource(R.string.edit_avatar_pick_animal), Modifier.padding(top = 18.dp))
            AnimalGrid(
                selected = state.animal.takeUnless { state.usePhoto },
                onSelect = onSelectAnimal,
                modifier = Modifier.padding(top = 6.dp),
            )
            SectionLabel(stringResource(R.string.edit_avatar_background), Modifier.padding(top = Spacing.lg))
            BackgroundSwatches(
                selected = state.background.takeUnless { state.usePhoto },
                onSelect = onSelectBackground,
                modifier = Modifier.padding(top = Spacing.xs),
            )
            SectionLabel(stringResource(R.string.edit_avatar_own_photo), Modifier.padding(top = Spacing.lg))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PhotoButton(
                    icon = R.drawable.ic_camera,
                    text = stringResource(R.string.edit_avatar_take_photo),
                    onClick = onTakePhoto,
                    modifier = Modifier.weight(1f),
                )
                PhotoButton(
                    icon = R.drawable.ic_image,
                    text = stringResource(R.string.edit_avatar_upload),
                    onClick = onUpload,
                    modifier = Modifier.weight(1f),
                )
            }
            val errorRes = state.errorRes
            Text(
                text = when {
                    errorRes != null -> stringResource(errorRes)
                    state.isPreparingPhoto -> stringResource(R.string.edit_avatar_preparing)
                    state.usePhoto -> stringResource(R.string.edit_avatar_photo_hint)
                    else -> ""
                },
                style = CeroTheme.type.secondary,
                color = if (errorRes != null) colors.errorText else colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.lg),
            )
        }
        PrimaryButton(
            text = stringResource(if (state.isSaving) R.string.edit_avatar_saving else R.string.edit_avatar_save),
            onClick = onSave,
            enabled = !state.isSaving && !state.isPreparingPhoto,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.bottomBarMargin)
                .padding(top = Spacing.sm, bottom = Spacing.lg),
        )
    }
}

@Composable
private fun EditAvatarTopBar(onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CircleIconButton(
            icon = R.drawable.ic_close,
            contentDescription = stringResource(R.string.cd_close),
            onClick = onClose,
        )
        CaptionText(stringResource(R.string.edit_avatar_title))
        Spacer(Modifier.size(Sizes.iconButton))
    }
}

@Composable
private fun AvatarPreview(state: EditAvatarUiState, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.edit_avatar_cd_preview)
    Box(
        modifier = modifier
            .size(132.dp)
            .border(1.dp, CeroTheme.colors.borderStrong, CircleShape)
            .padding(6.dp)
            .semantics { contentDescription = description },
    ) {
        val newPhoto = state.newPhoto
        when {
            state.usePhoto && newPhoto != null -> Image(
                bitmap = newPhoto,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape),
            )
            state.usePhoto -> Avatar(animal = state.previewAvatar, size = 120.dp)
            else -> AvatarFace(animal = state.animal, background = state.background.color, size = 120.dp)
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        CaptionText(text)
    }
}

@Composable
private fun AnimalGrid(
    selected: AvatarAnimal?,
    onSelect: (AvatarAnimal) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AvatarAnimal.entries.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { animal ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        AnimalOption(
                            animal = animal,
                            selected = animal == selected,
                            onClick = { onSelect(animal) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimalOption(animal: AvatarAnimal, selected: Boolean, onClick: () -> Unit) {
    val label = stringResource(animal.label)
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .border(2.dp, if (selected) CeroTheme.colors.textPrimary else Color.Transparent, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = withHaptic(CeroHaptic.Select, onClick))
            .semantics { contentDescription = label }
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Avatar(animal = animal, size = 72.dp)
    }
}

@Composable
private fun BackgroundSwatches(
    selected: AvatarBackground?,
    onSelect: (AvatarBackground) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AvatarBackground.entries.forEach { background ->
            val isSelected = background == selected
            val label = stringResource(background.label)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (isSelected) CeroTheme.colors.textPrimary else Color.Transparent, CircleShape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = withHaptic(CeroHaptic.Select) { onSelect(background) })
                    .semantics { contentDescription = label }
                    .padding(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(background.color)
                        .border(1.dp, Color.Black.copy(alpha = 0.12f), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun PhotoButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CeroTheme.colors
    Row(
        modifier = modifier
            .height(54.dp)
            .clip(CircleShape)
            .border(1.dp, colors.borderStrong, CircleShape)
            .clickable(onClick = withHaptic(CeroHaptic.Tap, onClick))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        CeroIcon(icon = icon, size = 20.dp, tint = colors.textPrimary)
        Text(
            text = text,
            style = CeroTheme.type.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
        )
    }
}

private val AvatarAnimal.label: Int
    get() = when (this) {
        AvatarAnimal.Fox -> R.string.edit_avatar_animal_fox
        AvatarAnimal.Cat -> R.string.edit_avatar_animal_cat
        AvatarAnimal.Bear -> R.string.edit_avatar_animal_bear
        AvatarAnimal.Frog -> R.string.edit_avatar_animal_frog
        AvatarAnimal.Owl -> R.string.edit_avatar_animal_owl
        AvatarAnimal.Rabbit -> R.string.edit_avatar_animal_rabbit
    }

@Preview(showBackground = true, backgroundColor = 0xFF1A1B1A, widthDp = 390, heightDp = 844)
@Composable
private fun EditAvatarDarkPreview() {
    CeroTheme(darkTheme = true) { EditAvatarContent(state = SampleEditAvatarUiState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EditAvatarLightPreview() {
    CeroTheme(darkTheme = false) {
        EditAvatarContent(state = SampleEditAvatarUiState.copy(animal = AvatarAnimal.Owl, background = AvatarBackground.Mint))
    }
}
