package com.crunchy.cero.services.auth

import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.StateFlow

interface AuthService {

    val sessionStatus: StateFlow<SessionStatus>

    suspend fun signUp(email: String, password: String, appUserId: String, userName: String, avatar: String?)
    suspend fun signIn(email: String, password: String)
    suspend fun signOut()
}