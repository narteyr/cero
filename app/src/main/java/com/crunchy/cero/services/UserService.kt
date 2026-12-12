package com.crunchy.cero.services

import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineScope
import com.crunchy.cero.services.sync.SyncService
import com.crunchy.cero.di.ApplicationScope
import com.crunchy.cero.data.local.SessionStore
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.remote.UsersApi
import com.crunchy.cero.exceptions.EmailAlreadyInUseException
import com.crunchy.cero.exceptions.InvalidCredentialsException
import com.crunchy.cero.exceptions.NotSignedInException
import com.crunchy.cero.exceptions.UserNotFoundException
import com.crunchy.cero.exceptions.InvalidEmailException
import com.crunchy.cero.exceptions.InvalidPasswordException
import com.crunchy.cero.exceptions.UserNameTakenException
import com.crunchy.cero.exceptions.UnsettledBalancesException
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.services.auth.AuthService
import com.crunchy.cero.services.auth.CredentialsValidator
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import com.crunchy.cero.ui.components.AvatarPhoto
import com.crunchy.cero.ui.components.UserAvatar
import javax.inject.Singleton


@Singleton
class UserService @Inject constructor(
    private val authService: AuthService,
    private val usersApi: UsersApi,
    private val userRepository: UserRepository,
    private val sessionStore: SessionStore,
    private val syncService: SyncService,
    private val avatarPhotoStore: AvatarPhotoStore,
    @ApplicationScope private val appScope: CoroutineScope,
) {

    suspend fun signUserWithEmailAndPassword(
        email: String,
        userName: String,
        userPassword: String,
        avatar: String? = null
    ): Result<User> {
        val credentials = validateCredentials(email, userName, userPassword)
            .getOrElse { return Result.failure(it) }

        return try {
            if (usersApi.isUserNameTaken(credentials.userName)) {
                return Result.failure(UserNameTakenException(credentials.userName))
            }
            val user = User(userName = credentials.userName, avatar = avatar)
            authService.signUp(credentials.email, userPassword, user.id, user.userName, user.avatar)
            userRepository.save(user)
            sessionStore.setCurrentUserId(user.id)
            Result.success(user)
        } catch (e: AuthRestException) {
            Result.failure(mapSignUpError(e, credentials))
        } catch (e: RestException) {
            Result.failure(e)
        } catch (e: HttpRequestException) {
            Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            Result.failure(e)
        }
    }

    suspend fun signIn(email: String, password: String): Result<User> {
        val cleanEmail = CredentialsValidator.validateEmail(email)
            .getOrElse { return Result.failure(it) }

        return try {
            authService.signIn(cleanEmail, password)
            val user = usersApi.getMyUser()
            if (user == null) {
                authService.signOut()
                return Result.failure(UserNotFoundException(cleanEmail))
            }
            userRepository.saveFromServer(user)
            sessionStore.setCurrentUserId(user.id)
            syncService.requestSync()
            Result.success(user)
        } catch (e: AuthRestException) {
            Result.failure(
                if (e.errorCode == AuthErrorCode.InvalidCredentials) InvalidCredentialsException() else e
            )
        } catch (e: RestException) {
            Result.failure(e)
        } catch (e: HttpRequestException) {
            Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            Result.failure(e)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun currentUser(): Flow<User?> = sessionStore.currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else userRepository.getById(id)
    }

    suspend fun restoreCurrentUser(userId: String) {
        if (userRepository.getById(userId).first() != null) return
        try {
            usersApi.getMyUser()?.let { userRepository.saveFromServer(it) }
        } catch (e: RestException) {
        } catch (e: HttpRequestException) {
        } catch (e: HttpRequestTimeoutException) {
        }
    }

    suspend fun updateAvatar(avatar: String): Result<User> {
        val me = currentUser().first() ?: return Result.failure(NotSignedInException())
        val updated = userRepository.save(me.copy(avatar = avatar))
        try {
            usersApi.updateProfile(updated.id, updated.avatar, updated.updatedAt)
            userRepository.markSyncedIfUnchanged(updated)
        } catch (e: RestException) {
        } catch (e: HttpRequestException) {
        } catch (e: HttpRequestTimeoutException) {
        }
        return Result.success(updated)
    }

    suspend fun updateAvatarPhoto(jpeg: ByteArray, fallback: UserAvatar): Result<User> {
        val me = currentUser().first() ?: return Result.failure(NotSignedInException())
        val version = System.currentTimeMillis()
        try {
            avatarPhotoStore.upload(me.id, version, jpeg)
        } catch (e: RestException) {
            return Result.failure(e)
        } catch (e: HttpRequestException) {
            return Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            return Result.failure(e)
        }
        return updateAvatar(fallback.copy(photo = AvatarPhoto(me.id, version)).encode())
    }

    suspend fun signOut() {
        appScope.async {
            syncService.push()
            syncService.wipeLocalData()
            avatarPhotoStore.clear()
            try {
                authService.signOut()
            } catch (e: RestException) {
            }
            sessionStore.clear()
        }.await()
    }

    suspend fun deleteAccount(): Result<Unit> = appScope.async {
        try {
            syncService.push()
            currentUser().first()?.let { avatarPhotoStore.remove(it.id) }
            usersApi.deleteMyAccount()
        } catch (e: RestException) {
            val unsettled = e.message.orEmpty().contains(UNSETTLED_BALANCES) || e.error.contains(UNSETTLED_BALANCES)
            return@async Result.failure(if (unsettled) UnsettledBalancesException() else e)
        } catch (e: HttpRequestException) {
            return@async Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            return@async Result.failure(e)
        }
        syncService.wipeLocalData()
        avatarPhotoStore.clear()
        try {
            authService.signOut()
        } catch (e: RestException) {
        }
        sessionStore.clear()
        Result.success(Unit)
    }.await()

    private suspend fun mapSignUpError(e: AuthRestException, credentials: Credentials): Throwable =
        when (e.errorCode) {
            AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists ->
                EmailAlreadyInUseException(credentials.email)
            AuthErrorCode.WeakPassword ->
                InvalidPasswordException(InvalidPasswordException.Reason.TOO_WEAK)
            AuthErrorCode.EmailAddressInvalid ->
                InvalidEmailException(InvalidEmailException.Reason.INVALID_FORMAT)
            AuthErrorCode.UnexpectedFailure -> explainUnexpectedFailure(e, credentials.userName)
            else -> e
        }

    private suspend fun explainUnexpectedFailure(original: AuthRestException, userName: String): Throwable = try {
        if (usersApi.isUserNameTaken(userName)) UserNameTakenException(userName) else original
    } catch (e: HttpRequestException) {
        e
    } catch (e: HttpRequestTimeoutException) {
        e
    } catch (e: RestException) {
        original
    }

    fun validateCredentials(email: String, userName: String, userPassword: String): Result<Credentials> {
        val cleanEmail = CredentialsValidator.validateEmail(email).getOrElse { return Result.failure(it) }
        val cleanUserName = CredentialsValidator.validateUserName(userName).getOrElse { return Result.failure(it) }
        CredentialsValidator.validatePassword(userPassword).getOrElse { return Result.failure(it) }
        return Result.success(Credentials(cleanEmail, cleanUserName))
    }

    data class Credentials(val email: String, val userName: String)
}

private const val UNSETTLED_BALANCES = "unsettled_balances"
