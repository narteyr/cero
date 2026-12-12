package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID


@Entity(tableName = "Users")
data class User (
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val updatedAt: Long = System.currentTimeMillis(),
    val userName: String,
    val avatar: String? = null,
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "id must not be blank" }
        require(userName.isNotBlank()) { "userName must not be blank" }
    }
}