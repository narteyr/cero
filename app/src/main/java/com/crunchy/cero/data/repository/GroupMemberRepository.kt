package com.crunchy.cero.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.crunchy.cero.data.local.dao.GroupMemberDao
import com.crunchy.cero.data.local.dao.GroupMemberName
import com.crunchy.cero.data.local.entity.GroupMember
import com.crunchy.cero.data.local.entity.User
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class GroupMemberRepository @Inject constructor(
    private val groupMemberDao: GroupMemberDao
) {

    suspend fun addMember(groupId: String, userId: String): Result<Unit> = try {
        groupMemberDao.addMember(
            GroupMember(
                groupId = groupId,
                userId = userId,
                updatedAt = System.currentTimeMillis(),
                isDeleted = false,
                isSynced = false,
            )
        )
        Result.success(Unit)
    } catch (e: SQLiteConstraintException) {
        Result.failure(e)
    }


    fun getGroupMembers(groupId: String): Flow<List<User>> {
        return groupMemberDao.getMembers(groupId)
    }

    fun getFriends(me: String): Flow<List<User>> = groupMemberDao.getFriends(me)

    suspend fun getUnsynced(): List<GroupMember> = groupMemberDao.getUnsynced()

    suspend fun markSyncedIfUnchanged(member: GroupMember) =
        groupMemberDao.markSyncedIfUnchanged(member.groupId, member.userId, member.updatedAt)

    fun getAllMemberNames(): Flow<List<GroupMemberName>> = groupMemberDao.getAllMemberNames()

    suspend fun saveFromServer(members: List<GroupMember>) = groupMemberDao.upsertFromServer(members)
}
