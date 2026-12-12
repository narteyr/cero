package com.crunchy.cero.exceptions

class InvalidUserNameException(val reason: Reason) : Exception("Invalid username: $reason") {
    enum class Reason { BLANK, TOO_SHORT, TOO_LONG, INVALID_CHARACTERS }
}
