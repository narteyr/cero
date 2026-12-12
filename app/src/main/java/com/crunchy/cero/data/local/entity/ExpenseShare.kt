package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "ExpenseShares",
    primaryKeys = ["expenseId", "userId"],
    foreignKeys = [
        ForeignKey(entity = Expense::class, parentColumns = ["id"], childColumns = ["expenseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = User::class, parentColumns = ["id"], childColumns = ["userId"]),
    ],
    indices = [Index("userId")],
)
data class ExpenseShare(
    val expenseId: String,
    val userId: String,
    val amountCents: Long,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
) {
    init {
        require(amountCents >= 0) { "amountCents must not be negative" }
    }
}
