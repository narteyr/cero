package com.crunchy.cero.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.crunchy.cero.data.local.entity.User
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Upsert
    suspend fun upsert(user: User)

    @Query("SELECT * FROM Users WHERE id = :id AND isDeleted = 0")
    fun getById(id: String): Flow<User?>

    @Query("SELECT * FROM Users WHERE isDeleted = 0")
    fun getAll(): Flow<List<User>>

    @Query("UPDATE Users SET isDeleted = 1, isSynced = 0, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM Users WHERE isSynced = 0")
    suspend fun getUnsynced(): List<User>

    @Query("UPDATE Users SET isSynced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("UPDATE Users SET isSynced = 1 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSyncedIfUnchanged(id: String, updatedAt: Long)

    @Query("SELECT * FROM Users WHERE id = :id")
    suspend fun findById(id: String): User?

    @Transaction
    suspend fun upsertFromServer(users: List<User>) {
        users.forEach { incoming ->
            val local = findById(incoming.id)
            if (local == null || local.isSynced || local.updatedAt <= incoming.updatedAt) upsert(incoming)
        }
    }

    @Query("SELECT id FROM Users")
    suspend fun allIds(): List<String>

    @Query("SELECT id FROM Users WHERE id IN (:ids)")
    suspend fun existingIds(ids: List<String>): List<String>
}
