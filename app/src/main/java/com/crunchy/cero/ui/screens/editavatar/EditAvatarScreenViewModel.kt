package com.crunchy.cero.ui.screens.editavatar

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.R
import com.crunchy.cero.exceptions.toMessageRes
import com.crunchy.cero.services.AvatarPhotoStore
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.camera.CameraService
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.AvatarBackground
import com.crunchy.cero.ui.components.AvatarPhoto
import com.crunchy.cero.ui.components.UserAvatar
import com.crunchy.cero.ui.components.userAvatar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditAvatarUiState(
    val animal: AvatarAnimal,
    val background: AvatarBackground,
    val usePhoto: Boolean = false,
    val existingPhoto: AvatarPhoto? = null,
    val newPhoto: ImageBitmap? = null,
    val isPreparingPhoto: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    @StringRes val errorRes: Int? = null,
) {
    val hasPhoto: Boolean get() = newPhoto != null || existingPhoto != null
    val previewAvatar: UserAvatar get() = UserAvatar(animal, background, existingPhoto.takeIf { usePhoto })
}

val SampleEditAvatarUiState = EditAvatarUiState(
    animal = AvatarAnimal.Fox,
    background = AvatarBackground.Apricot,
)

@HiltViewModel
class EditAvatarScreenViewModel @Inject constructor(
    private val userService: UserService,
    private val photoStore: AvatarPhotoStore,
    private val cameraService: CameraService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SampleEditAvatarUiState)
    val uiState: StateFlow<EditAvatarUiState> = _uiState.asStateFlow()

    private var pendingJpeg: ByteArray? = null

    init {
        viewModelScope.launch {
            val current = userService.currentUser().first()?.userAvatar ?: return@launch
            _uiState.update {
                it.copy(
                    animal = current.animal,
                    background = current.background ?: AvatarBackground.Apricot,
                    usePhoto = current.photo != null,
                    existingPhoto = current.photo,
                )
            }
        }
    }

    fun selectAnimal(animal: AvatarAnimal) {
        _uiState.update { it.copy(animal = animal, usePhoto = false, errorRes = null) }
    }

    fun selectBackground(background: AvatarBackground) {
        _uiState.update { it.copy(background = background, usePhoto = false, errorRes = null) }
    }

    fun newCameraUri(): Uri = cameraService.newPhotoUri()

    fun onPhotoPicked(uri: Uri) {
        _uiState.update { it.copy(isPreparingPhoto = true, errorRes = null) }
        viewModelScope.launch {
            val prepared = try {
                photoStore.prepare(uri)
            } catch (e: Exception) {
                null
            }
            cameraService.discard(uri)
            if (prepared == null) {
                _uiState.update { it.copy(isPreparingPhoto = false, errorRes = R.string.edit_avatar_photo_failed) }
                return@launch
            }
            pendingJpeg = prepared.jpeg
            _uiState.update { it.copy(isPreparingPhoto = false, usePhoto = true, newPhoto = prepared.preview) }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isPreparingPhoto) return
        _uiState.update { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            val base = UserAvatar(state.animal, state.background)
            val jpeg = pendingJpeg
            val result = when {
                state.usePhoto && state.newPhoto != null && jpeg != null -> userService.updateAvatarPhoto(jpeg, base)
                state.usePhoto && state.existingPhoto != null -> userService.updateAvatar(base.copy(photo = state.existingPhoto).encode())
                else -> userService.updateAvatar(base.encode())
            }
            result
                .onSuccess {
                    pendingJpeg = null
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSaving = false, errorRes = error.toMessageRes()) }
                }
        }
    }
}
