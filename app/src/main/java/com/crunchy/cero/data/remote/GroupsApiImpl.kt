package com.crunchy.cero.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject

class GroupsApiImpl @Inject constructor(private val supabase: SupabaseClient) : GroupsApi {

    override suspend fun upsertGroup(group: GroupDto) {
        supabase.from("groups").upsert(group) {
            onConflict = "id"
            defaultToNull = false
        }
    }

    override suspend fun upsertMember(member: GroupMemberDto) {
        supabase.from("group_members").upsert(member) {
            onConflict = "group_id,user_id"
            defaultToNull = false
        }
    }

    override suspend fun groupsChangedSince(cursor: String?, limit: Long): List<GroupRecord> =
        supabase.from("groups").select(Columns.list(GROUP_COLUMNS)) {
            if (cursor != null) filter { gt("server_updated_at", cursor) }
            order("server_updated_at", Order.ASCENDING)
            limit(limit)
        }.decodeList<GroupRecord>()

    override suspend fun membersChangedSince(cursor: String?, limit: Long): List<GroupMemberRecord> =
        supabase.from("group_members").select(Columns.list(MEMBER_COLUMNS)) {
            if (cursor != null) filter { gt("server_updated_at", cursor) }
            order("server_updated_at", Order.ASCENDING)
            limit(limit)
        }.decodeList<GroupMemberRecord>()

    override suspend fun groupsByIds(ids: List<String>): List<GroupRecord> {
        if (ids.isEmpty()) return emptyList()
        return supabase.from("groups").select(Columns.list(GROUP_COLUMNS)) {
            filter { isIn("id", ids) }
        }.decodeList<GroupRecord>()
    }

    private companion object {
        val GROUP_COLUMNS = listOf("id", "name", "is_direct", "currency", "updated_at", "is_deleted", "server_updated_at")
        val MEMBER_COLUMNS = listOf("group_id", "user_id", "joined_at", "updated_at", "is_deleted", "server_updated_at")
    }
}
