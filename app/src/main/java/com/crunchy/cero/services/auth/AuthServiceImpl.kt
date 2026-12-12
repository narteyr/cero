package com.crunchy.cero.services.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class AuthServiceImpl @Inject constructor(private val supabase: SupabaseClient): AuthService {
    override val sessionStatus: StateFlow<SessionStatus>
        get() = supabase.auth.sessionStatus

    override suspend fun signUp(
        email: String,
        password: String,
        appUserId: String,
        userName: String,
        avatar: String?
    ) {
        supabase.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("app_user_id", appUserId)
                put("user_name", userName)
                avatar?.let { put("avatar", it) }
            }
        }
    }

    override suspend fun signIn(email: String, password: String) {
       supabase.auth.signInWith(Email) {
           this.email = email
           this.password = password
       }
    }

    override suspend fun signOut() {
        try {
            supabase.auth.signOut()
        } catch (e: HttpRequestException) {
            supabase.auth.clearSession()
        } catch (e: HttpRequestTimeoutException) {
            supabase.auth.clearSession()
        }
    }
}