package com.crunchy.cero.exceptions

class UserNameTakenException(val userName: String) : Exception("Username '$userName' is already taken")
