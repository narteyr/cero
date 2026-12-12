package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "PaymentHandles",
    primaryKeys = ["userId", "methodId"],
    foreignKeys = [
        ForeignKey(entity = User::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("userId")],
)
data class PaymentHandle(
    val userId: String,
    val methodId: String,
    val handle: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
) {
    init {
        require(userId.isNotBlank()) { "userId must not be blank" }
        require(methodId.isNotBlank()) { "methodId must not be blank" }
        require(handle.isNotBlank()) { "handle must not be blank" }
    }
}
