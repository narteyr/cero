package com.crunchy.cero.exceptions

class InvalidExpenseException(val reason: Reason) : Exception("Invalid expense: $reason") {
    enum class Reason { DESCRIPTION_BLANK, AMOUNT_NOT_POSITIVE, NO_ONE_IN_SPLIT, SHARES_DONT_ADD_UP, NOT_A_MEMBER, RATE_INVALID }
}
