package com.crunchy.cero.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.crunchy.cero.data.local.entity.PaymentHandle
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentHandleDao {

    @Upsert
    suspend fun upsert(handle: PaymentHandle)

    @Query("SELECT * FROM PaymentHandles WHERE userId = :userId AND isDeleted = 0")
    fun getForUser(userId: String): Flow<List<PaymentHandle>>

    @Query("SELECT * FROM PaymentHandles WHERE userId = :userId AND methodId = :methodId")
    suspend fun find(userId: String, methodId: String): PaymentHandle?

    @Query("SELECT * FROM PaymentHandles WHERE isSynced = 0")
    suspend fun getUnsynced(): List<PaymentHandle>

    @Query("UPDATE PaymentHandles SET isSynced = 1 WHERE userId = :userId AND methodId = :methodId AND updatedAt = :updatedAt")
    suspend fun markSyncedIfUnchanged(userId: String, methodId: String, updatedAt: Long)

    @Query("DELETE FROM PaymentHandles WHERE userId != :me AND isSynced = 1")
    suspend fun deleteOthers(me: String)

    @Transaction
    suspend fun replaceFromServer(me: String, handles: List<PaymentHandle>) {
        deleteOthers(me)
        handles.forEach { incoming ->
            val local = find(incoming.userId, incoming.methodId)
            if (local == null || local.isSynced || local.updatedAt <= incoming.updatedAt) upsert(incoming)
        }
    }
}
