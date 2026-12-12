package com.crunchy.cero.ui.screens.editavatar

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import com.crunchy.cero.R
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.theme.AvatarColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class AvatarBackground(val color: Color, @StringRes val label: Int) {
    Apricot(AvatarColors.Apricot, R.string.edit_avatar_colour_apricot),
    Lilac(AvatarColors.Lilac, R.string.edit_avatar_colour_lilac),
    Sky(AvatarColors.Sky, R.string.edit_avatar_colour_sky),
    Butter(AvatarColors.Butter, R.string.edit_avatar_colour_butter),
    Pink(AvatarColors.Pink, R.string.edit_avatar_colour_pink),
    Mint(AvatarColors.Mint, R.string.edit_avatar_colour_mint),
}

data class EditAvatarUiState(
    val animal: AvatarAnimal,
    val background: AvatarBackground,
)

val SampleEditAvatarUiState = EditAvatarUiState(
    animal = AvatarAnimal.Fox,
    background = AvatarBackground.Apricot,
)

@HiltViewModel
class EditAvatarScreenViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SampleEditAvatarUiState)
    val uiState: StateFlow<EditAvatarUiState> = _uiState.asStateFlow()

    fun selectAnimal(animal: AvatarAnimal) {
        _uiState.update { it.copy(animal = animal) }
    }

    fun selectBackground(background: AvatarBackground) {
        _uiState.update { it.copy(background = background) }
    }
}
