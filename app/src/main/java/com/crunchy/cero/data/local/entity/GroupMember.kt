package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index



@Entity(
    tableName = "GroupMembers",
    primaryKeys = ["groupId", "userId"],
    foreignKeys = [
        ForeignKey(entity = Group::class, parentColumns = ["id"], childColumns = ["groupId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = User::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("userId")],
)
data class GroupMember (
    val groupId: String,
    val userId: String,
    val joinedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false
)