package com.crunchy.cero.data.repository

import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.local.dao.UserDao
import com.crunchy.cero.data.remote.UsersApi
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class UserRepository @Inject constructor(
    private val userDao: UserDao,
    private val usersApi: UsersApi
) {

    fun getAll(): Flow<List<User>> = userDao.getAll()

    fun getById(id: String): Flow<User?> = userDao.getById(id)

    suspend fun save(user: User): User {
        val saved = user.copy(updatedAt = System.currentTimeMillis(), isSynced = false)
        userDao.upsert(saved)
        return saved
    }

    suspend fun saveFromServer(user: User) = userDao.upsert(user.copy(isSynced = true))

    suspend fun getUnsynced(): List<User> = userDao.getUnsynced()

    suspend fun markSyncedIfUnchanged(user: User) = userDao.markSyncedIfUnchanged(user.id, user.updatedAt)

    suspend fun findByUserName(userName: String): User? = usersApi.findByUserName(userName)

    suspend fun allIds(): List<String> = userDao.allIds()

    suspend fun saveAllFromServer(users: List<User>) = userDao.upsertFromServer(users)

    suspend fun existingIds(ids: List<String>): Set<String> =
        if (ids.isEmpty()) emptySet() else userDao.existingIds(ids).toSet()
}
