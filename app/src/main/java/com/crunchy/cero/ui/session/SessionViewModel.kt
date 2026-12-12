package com.crunchy.cero.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.SessionStore
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.auth.AuthService
import com.crunchy.cero.services.sync.SyncService
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val userId: String) : SessionState
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    authService: AuthService,
    sessionStore: SessionStore,
    private val userService: UserService,
    private val syncService: SyncService,
) : ViewModel() {

    val state: StateFlow<SessionState> =
        combine(authService.sessionStatus, sessionStore.currentUserId) { status, userId ->
            when (status) {
                SessionStatus.Initializing -> SessionState.Loading
                is SessionStatus.Authenticated, is SessionStatus.RefreshFailure ->
                    if (userId != null) SessionState.SignedIn(userId) else SessionState.SignedOut
                is SessionStatus.NotAuthenticated -> SessionState.SignedOut
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SessionState.Loading
        )

    init {
        viewModelScope.launch {
            state
                .filterIsInstance<SessionState.SignedIn>()
                .map { it.userId }
                .distinctUntilChanged()
                .collect { userId ->
                    userService.restoreCurrentUser(userId)
                    syncService.requestSync()
                }
        }
    }
}
