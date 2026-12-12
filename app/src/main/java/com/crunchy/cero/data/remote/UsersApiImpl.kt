package com.crunchy.cero.data.remote

import com.crunchy.cero.data.local.entity.User
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject


class UsersApiImpl @Inject constructor(private val supabase: SupabaseClient): UsersApi {
    override suspend fun findByUserName(userName: String): User? {
        return supabase.postgrest.rpc(
            "find_user_by_username",
            buildJsonObject {
                put("name", userName)
            }
        ).decodeSingleOrNull<UserDto>()?.toEntity()
    }

    override suspend fun isUserNameTaken(userName: String): Boolean {
        val result = supabase.postgrest.rpc(
            "is_user_name_taken",
            buildJsonObject { put("name", userName) })
        return result.decodeAs<Boolean>()
    }

    override suspend fun getMyUser(): User? {
        return supabase.postgrest.rpc("get_my_user").decodeSingleOrNull<UserDto>()?.toEntity()
    }

    override suspend fun updateProfile(userId: String, avatar: String?, updatedAt: Long) {
        supabase.from("users").update(UserProfileUpdate(avatar, updatedAt)) {
            filter { eq("id", userId) }
        }
    }

    override suspend fun deleteMyAccount() {
        supabase.postgrest.rpc("delete_my_account")
    }

    override suspend fun usersByIds(ids: List<String>): List<User> {
        if (ids.isEmpty()) return emptyList()
        return supabase.from("users")
            .select(Columns.list("id", "user_name", "avatar", "updated_at", "is_deleted")) {
                filter { isIn("id", ids) }
            }
            .decodeList<UserDto>()
            .map { it.toEntity() }
    }
}
