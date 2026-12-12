package com.crunchy.cero.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "Expenses",
    foreignKeys = [
        ForeignKey(entity = Group::class, parentColumns = ["id"], childColumns = ["groupId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = User::class, parentColumns = ["id"], childColumns = ["paidBy"]),
    ],
    indices = [Index("groupId"), Index("paidBy")],
)
data class Expense(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val groupId: String,
    val description: String,
    val amountCents: Long,
    val paidBy: String,
    val isSettlement: Boolean = false,
    val originalCurrency: String = DEFAULT_CURRENCY,
    val originalAmountCents: Long = amountCents,
    val exchangeRate: Double = 1.0,
    val category: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val isSynced: Boolean = false,
) {
    init {
        require(id.isNotBlank()) { "id must not be blank" }
        require(groupId.isNotBlank()) { "groupId must not be blank" }
        require(description.isNotBlank()) { "description must not be blank" }
        require(paidBy.isNotBlank()) { "paidBy must not be blank" }
        require(amountCents > 0) { "amountCents must be positive" }
        require(originalAmountCents > 0) { "originalAmountCents must be positive" }
        require(exchangeRate > 0.0) { "exchangeRate must be positive" }
    }
}
