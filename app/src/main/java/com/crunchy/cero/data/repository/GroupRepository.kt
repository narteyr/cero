package com.crunchy.cero.data.repository

import com.crunchy.cero.data.local.dao.GroupsDao
import com.crunchy.cero.data.local.entity.Group
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map


@Singleton
class GroupRepository @Inject constructor(
    private val groupsDao: GroupsDao,
) {
    fun getAll(): Flow<List<Group>> = groupsDao.getAll()

    fun getById(id: String): Flow<Group?> = groupsDao.getById(id)

    suspend fun findById(id: String): Group? = groupsDao.findById(id)

    fun currencyById(): Flow<Map<String, String>> =
        groupsDao.getCurrencies().map { rows -> rows.associate { it.id to it.currency } }

    suspend fun createGroup(group: Group) {
        groupsDao.upsert(group.copy(updatedAt = System.currentTimeMillis(), isSynced = false))
    }

    suspend fun getUnsynced(): List<Group> = groupsDao.getUnsynced()

    suspend fun markSyncedIfUnchanged(group: Group) = groupsDao.markSyncedIfUnchanged(group.id, group.updatedAt)

    suspend fun saveFromServer(groups: List<Group>) = groupsDao.upsertFromServer(groups)

    suspend fun existingIds(ids: List<String>): Set<String> =
        if (ids.isEmpty()) emptySet() else groupsDao.existingIds(ids).toSet()
}
