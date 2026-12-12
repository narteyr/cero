package com.crunchy.cero.ui.screens.username

import androidx.lifecycle.ViewModel
import com.crunchy.cero.ui.components.AvatarAnimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class UsernameStatus { Blank, TooShort, TooLong, InvalidCharacters, Taken, Available }

data class UsernameUiState(
    val username: String,
    val animal: AvatarAnimal,
    val status: UsernameStatus,
) {
    val canSubmit: Boolean get() = status == UsernameStatus.Available
}

private val TakenUsernames = setOf("ama", "yaw", "kofi", "lena", "admin", "cero")
private val UsernamePattern = Regex("^[a-zA-Z0-9_.]+$")

fun usernameStatus(username: String): UsernameStatus = when {
    username.isBlank() -> UsernameStatus.Blank
    username.length < 3 -> UsernameStatus.TooShort
    username.length > 20 -> UsernameStatus.TooLong
    !UsernamePattern.matches(username) -> UsernameStatus.InvalidCharacters
    username.lowercase() in TakenUsernames -> UsernameStatus.Taken
    else -> UsernameStatus.Available
}

val SampleUsernameUiState = UsernameUiState(
    username = "richmond",
    animal = AvatarAnimal.Fox,
    status = UsernameStatus.Available,
)

@HiltViewModel
class UsernameScreenViewModel @Inject constructor() : ViewModel() {
    private val _uiState = MutableStateFlow(SampleUsernameUiState)
    val uiState: StateFlow<UsernameUiState> = _uiState.asStateFlow()

    fun onUsernameChange(value: String) {
        val trimmed = value.trim().removePrefix("@")
        _uiState.update { it.copy(username = trimmed, status = usernameStatus(trimmed)) }
    }

    fun selectAnimal(animal: AvatarAnimal) {
        _uiState.update { it.copy(animal = animal) }
    }

    fun createAccount(onCreated: () -> Unit) {
        if (_uiState.value.canSubmit) onCreated()
    }
}
