package com.crunchy.cero.exceptions

data class UserNotFoundException(val userName: String): Exception("User '$userName' not found")