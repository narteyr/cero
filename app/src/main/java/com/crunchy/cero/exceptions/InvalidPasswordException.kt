package com.crunchy.cero.exceptions

class InvalidPasswordException(val reason: Reason) : Exception("Invalid password: $reason") {
    enum class Reason { TOO_SHORT, NO_LETTER, NO_DIGIT, TOO_WEAK }
}
