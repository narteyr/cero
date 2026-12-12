package com.crunchy.cero.data.repository

import com.crunchy.cero.data.local.dao.PaymentHandleDao
import com.crunchy.cero.data.local.entity.PaymentHandle
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentHandleRepository @Inject constructor(
    private val dao: PaymentHandleDao,
) {
    fun getForUser(userId: String): Flow<List<PaymentHandle>> = dao.getForUser(userId)

    suspend fun save(userId: String, methodId: String, handle: String) {
        dao.upsert(PaymentHandle(userId = userId, methodId = methodId, handle = handle, updatedAt = System.currentTimeMillis()))
    }

    suspend fun remove(userId: String, methodId: String) {
        val existing = dao.find(userId, methodId) ?: return
        dao.upsert(existing.copy(isDeleted = true, isSynced = false, updatedAt = System.currentTimeMillis()))
    }

    suspend fun getUnsynced(): List<PaymentHandle> = dao.getUnsynced()

    suspend fun markSyncedIfUnchanged(handle: PaymentHandle) =
        dao.markSyncedIfUnchanged(handle.userId, handle.methodId, handle.updatedAt)

    suspend fun replaceFromServer(me: String, handles: List<PaymentHandle>) = dao.replaceFromServer(me, handles)
}
