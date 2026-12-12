package com.crunchy.cero.exceptions

class InvalidEmailException(val reason: Reason) : Exception("Invalid email: $reason") {
    enum class Reason { BLANK, INVALID_FORMAT }
}
