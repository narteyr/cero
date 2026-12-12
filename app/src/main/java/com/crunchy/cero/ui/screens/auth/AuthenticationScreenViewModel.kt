package com.crunchy.cero.ui.screens.auth

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.R
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.auth.AuthService
import com.crunchy.cero.exceptions.toMessageRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject



sealed interface AuthenticationUiState {
    object Init: AuthenticationUiState
    object Loading: AuthenticationUiState
    data class Success(@StringRes val messageRes: Int): AuthenticationUiState
    data class Error(@StringRes val messageRes: Int): AuthenticationUiState
}

@HiltViewModel
class AuthenticationScreenViewModel @Inject constructor(
    private val authService: AuthService,
    private val userService: UserService
): ViewModel() {

    var authenticationUiState by mutableStateOf<AuthenticationUiState>(AuthenticationUiState.Init)
        private set

    fun clearMessage() {
        if (authenticationUiState !is AuthenticationUiState.Loading) authenticationUiState = AuthenticationUiState.Init
    }

    fun signUp(email: String, userName: String, password: String) {
        if (authenticationUiState is AuthenticationUiState.Loading) return
        authenticationUiState = AuthenticationUiState.Loading
        viewModelScope.launch {
            authenticationUiState = userService.signUserWithEmailAndPassword(email, userName, password)
                .fold(
                    onSuccess = { AuthenticationUiState.Success(R.string.sign_up_success) },
                    onFailure = { AuthenticationUiState.Error(it.toMessageRes()) }
                )
        }
    }

    fun signIn(email: String, password: String) {
        if (authenticationUiState is AuthenticationUiState.Loading) return
        authenticationUiState = AuthenticationUiState.Loading
        viewModelScope.launch {
            authenticationUiState = userService.signIn(email, password)
                .fold(
                    onSuccess = { AuthenticationUiState.Success(R.string.sign_in_success) },
                    onFailure = { AuthenticationUiState.Error(it.toMessageRes()) }
                )
        }
    }
}
