package com.crunchy.cero.services.auth

import android.util.Patterns
import com.crunchy.cero.exceptions.InvalidEmailException
import com.crunchy.cero.exceptions.InvalidPasswordException
import com.crunchy.cero.exceptions.InvalidUserNameException

object CredentialsValidator {

    private const val USERNAME_MIN = 3
    private const val USERNAME_MAX = 20
    private const val PASSWORD_MIN = 6
    private val USERNAME_PATTERN = Regex("^[a-zA-Z0-9_.]+$")

    fun validateUserName(raw: String): Result<String> {
        val name = raw.trim()
        val reason = when {
            name.isEmpty() -> InvalidUserNameException.Reason.BLANK
            name.length < USERNAME_MIN -> InvalidUserNameException.Reason.TOO_SHORT
            name.length > USERNAME_MAX -> InvalidUserNameException.Reason.TOO_LONG
            !USERNAME_PATTERN.matches(name) -> InvalidUserNameException.Reason.INVALID_CHARACTERS
            else -> return Result.success(name)
        }
        return Result.failure(InvalidUserNameException(reason))
    }

    fun validatePassword(password: String): Result<Unit> {
        val reason = when {
            password.length < PASSWORD_MIN -> InvalidPasswordException.Reason.TOO_SHORT
            password.none { it.isLetter() } -> InvalidPasswordException.Reason.NO_LETTER
            password.none { it.isDigit() } -> InvalidPasswordException.Reason.NO_DIGIT
            else -> return Result.success(Unit)
        }
        return Result.failure(InvalidPasswordException(reason))
    }

    fun validateEmail(raw: String): Result<String> {
        val email = raw.trim()
        val reason = when {
            email.isEmpty() -> InvalidEmailException.Reason.BLANK
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> InvalidEmailException.Reason.INVALID_FORMAT
            else -> return Result.success(email)
        }
        return Result.failure(InvalidEmailException(reason))
    }
}
