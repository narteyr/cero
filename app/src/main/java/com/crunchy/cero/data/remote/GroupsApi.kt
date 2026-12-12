package com.crunchy.cero.data.remote

interface GroupsApi {
    suspend fun upsertGroup(group: GroupDto)
    suspend fun upsertMember(member: GroupMemberDto)
    suspend fun groupsChangedSince(cursor: String?, limit: Long): List<GroupRecord>
    suspend fun membersChangedSince(cursor: String?, limit: Long): List<GroupMemberRecord>
    suspend fun groupsByIds(ids: List<String>): List<GroupRecord>
}
