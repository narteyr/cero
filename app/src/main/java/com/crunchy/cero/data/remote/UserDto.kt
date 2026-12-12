package com.crunchy.cero.data.remote

import com.crunchy.cero.data.local.entity.User
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Serializable
data class UserDto (
    val id: String,
    @SerialName("user_name") val userName: String,
    @SerialName("avatar") val avatar: String? = null,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean
) {

    fun toEntity (): User = User(
        id = id,
        userName = userName,
        avatar = avatar,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true
    )

}

@Serializable
data class UserProfileUpdate(
    @SerialName("avatar") val avatar: String?,
    @SerialName("updated_at") val updatedAt: Long,
)
