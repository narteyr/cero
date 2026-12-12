package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID


@Entity(tableName = "UserGroup")
data class Group (
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val isDirect: Boolean = false,
    val currency: String = DEFAULT_CURRENCY,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "id must not be blank" }
        require(name.isNotBlank()) { "name must not be blank" }
    }
}

const val DEFAULT_CURRENCY = "USD"
