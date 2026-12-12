package com.crunchy.cero.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.crunchy.cero.data.local.entity.Group
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupsDao {
    @Upsert
    suspend fun upsert(group: Group)

    @Query("SELECT * FROM UserGroup WHERE id = :id AND isDeleted = 0")
    fun getById(id: String): Flow<Group?>

    @Query("SELECT * FROM UserGroup WHERE isDeleted = 0 AND isDirect = 0 ORDER BY name")
    fun getAll(): Flow<List<Group>>

    @Query("SELECT id, currency FROM UserGroup WHERE isDeleted = 0")
    fun getCurrencies(): Flow<List<GroupCurrency>>

    @Query("UPDATE UserGroup SET isDeleted = 1, isSynced = 0, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM UserGroup WHERE isSynced = 0")
    suspend fun getUnsynced(): List<Group>

    @Query("UPDATE UserGroup SET isSynced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("UPDATE UserGroup SET isSynced = 1 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSyncedIfUnchanged(id: String, updatedAt: Long)

    @Query("SELECT * FROM UserGroup WHERE id = :id")
    suspend fun findById(id: String): Group?

    @Query("SELECT id FROM UserGroup WHERE id IN (:ids)")
    suspend fun existingIds(ids: List<String>): List<String>

    @Transaction
    suspend fun upsertFromServer(groups: List<Group>) {
        groups.forEach { incoming ->
            val local = findById(incoming.id)
            if (local == null || local.isSynced || local.updatedAt <= incoming.updatedAt) upsert(incoming)
        }
    }
}

data class GroupCurrency(val id: String, val currency: String)
