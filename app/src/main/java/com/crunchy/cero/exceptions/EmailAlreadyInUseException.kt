package com.crunchy.cero.exceptions

class EmailAlreadyInUseException(val email: String) : Exception("An account with '$email' already exists")
