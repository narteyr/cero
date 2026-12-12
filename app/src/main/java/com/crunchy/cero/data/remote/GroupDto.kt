package com.crunchy.cero.data.remote

import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.Group
import com.crunchy.cero.data.local.entity.GroupMember
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GroupDto(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("is_direct") val isDirect: Boolean,
    @SerialName("currency") val currency: String = DEFAULT_CURRENCY,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
) {
    fun toEntity(): Group = Group(
        id = id,
        name = name,
        isDirect = isDirect,
        currency = currency,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}

@Serializable
data class GroupMemberDto(
    @SerialName("group_id") val groupId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("joined_at") val joinedAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
) {
    fun toEntity(): GroupMember = GroupMember(
        groupId = groupId,
        userId = userId,
        joinedAt = joinedAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}

fun Group.toDto(): GroupDto = GroupDto(
    id = id,
    name = name,
    isDirect = isDirect,
    currency = currency,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
)

fun GroupMember.toDto(): GroupMemberDto = GroupMemberDto(
    groupId = groupId,
    userId = userId,
    joinedAt = joinedAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
)

@Serializable
data class GroupRecord(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("is_direct") val isDirect: Boolean,
    @SerialName("currency") val currency: String = DEFAULT_CURRENCY,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("server_updated_at") val serverUpdatedAt: String,
) {
    fun toEntity(): Group = Group(
        id = id,
        name = name,
        isDirect = isDirect,
        currency = currency,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}

@Serializable
data class GroupMemberRecord(
    @SerialName("group_id") val groupId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("joined_at") val joinedAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("server_updated_at") val serverUpdatedAt: String,
) {
    fun toEntity(): GroupMember = GroupMember(
        groupId = groupId,
        userId = userId,
        joinedAt = joinedAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}
