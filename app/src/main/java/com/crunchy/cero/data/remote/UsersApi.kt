package com.crunchy.cero.data.remote

import com.crunchy.cero.data.local.entity.User

interface UsersApi {
    suspend fun findByUserName(userName: String): User?
    suspend fun isUserNameTaken(userName: String): Boolean
    suspend fun getMyUser(): User?
    suspend fun updateProfile(userId: String, avatar: String?, updatedAt: Long)
    suspend fun usersByIds(ids: List<String>): List<User>
    suspend fun deleteMyAccount()
}
