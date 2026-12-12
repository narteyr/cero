package com.crunchy.cero.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.crunchy.cero.data.local.entity.GroupMember
import com.crunchy.cero.data.local.entity.User
import kotlinx.coroutines.flow.Flow


data class GroupMemberName(
    val groupId: String,
    val userId: String,
    val userName: String,
)

@Dao
interface GroupMemberDao {

    @Query("""
        SELECT GroupMembers.groupId AS groupId, Users.id AS userId, Users.userName AS userName
        FROM GroupMembers
        INNER JOIN Users ON Users.id = GroupMembers.userId
        WHERE GroupMembers.isDeleted = 0 AND Users.isDeleted = 0
        ORDER BY Users.userName
    """)
    fun getAllMemberNames(): Flow<List<GroupMemberName>>


    @Query("""
        SELECT Users.* FROM Users
        INNER JOIN GroupMembers ON GroupMembers.userId = Users.id
        WHERE GroupMembers.groupId = :groupId
            AND GroupMembers.isDeleted = 0 AND Users.isDeleted = 0
        ORDER BY Users.userName
    """)
    fun getMembers(groupId: String): Flow<List<User>>

    @Query("""
        SELECT DISTINCT Users.* FROM Users
        INNER JOIN GroupMembers AS them ON them.userId = Users.id
        INNER JOIN GroupMembers AS mine ON mine.groupId = them.groupId
        INNER JOIN UserGroup ON UserGroup.id = them.groupId
        WHERE mine.userId = :me
            AND Users.id != :me
            AND UserGroup.isDirect = 1
            AND UserGroup.isDeleted = 0
            AND them.isDeleted = 0
            AND mine.isDeleted = 0
            AND Users.isDeleted = 0
        ORDER BY Users.userName
    """)
    fun getFriends(me: String): Flow<List<User>>

    @Upsert
    suspend fun addMember(member: GroupMember): Long

    @Query("SELECT * FROM GroupMembers WHERE isSynced = 0")
    suspend fun getUnsynced(): List<GroupMember>

    @Query("UPDATE GroupMembers SET isSynced = 1 WHERE groupId = :groupId AND userId = :userId AND updatedAt = :updatedAt")
    suspend fun markSyncedIfUnchanged(groupId: String, userId: String, updatedAt: Long)

    @Query("SELECT * FROM GroupMembers WHERE groupId = :groupId AND userId = :userId")
    suspend fun find(groupId: String, userId: String): GroupMember?

    @Transaction
    suspend fun upsertFromServer(members: List<GroupMember>) {
        members.forEach { incoming ->
            val local = find(incoming.groupId, incoming.userId)
            if (local == null || local.isSynced || local.updatedAt <= incoming.updatedAt) addMember(incoming)
        }
    }
}
