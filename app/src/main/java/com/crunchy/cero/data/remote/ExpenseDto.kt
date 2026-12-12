package com.crunchy.cero.data.remote

import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.Expense
import com.crunchy.cero.data.local.entity.ExpenseShare
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExpenseDto(
    @SerialName("id") val id: String,
    @SerialName("group_id") val groupId: String,
    @SerialName("description") val description: String,
    @SerialName("amount_cents") val amountCents: Long,
    @SerialName("paid_by") val paidBy: String,
    @SerialName("is_settlement") val isSettlement: Boolean,
    @SerialName("original_currency") val originalCurrency: String,
    @SerialName("original_amount_cents") val originalAmountCents: Long,
    @SerialName("exchange_rate") val exchangeRate: Double,
    @SerialName("category") val category: String?,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
)

@Serializable
data class ExpenseShareDto(
    @SerialName("expense_id") val expenseId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("amount_cents") val amountCents: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
)

@Serializable
data class ExpenseRecord(
    @SerialName("id") val id: String,
    @SerialName("group_id") val groupId: String,
    @SerialName("description") val description: String,
    @SerialName("amount_cents") val amountCents: Long,
    @SerialName("paid_by") val paidBy: String,
    @SerialName("is_settlement") val isSettlement: Boolean,
    @SerialName("original_currency") val originalCurrency: String = DEFAULT_CURRENCY,
    @SerialName("original_amount_cents") val originalAmountCents: Long? = null,
    @SerialName("exchange_rate") val exchangeRate: Double = 1.0,
    @SerialName("category") val category: String? = null,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("server_updated_at") val serverUpdatedAt: String,
) {
    fun toEntity(): Expense = Expense(
        id = id,
        groupId = groupId,
        description = description,
        amountCents = amountCents,
        paidBy = paidBy,
        isSettlement = isSettlement,
        originalCurrency = originalCurrency,
        originalAmountCents = originalAmountCents ?: amountCents,
        exchangeRate = exchangeRate,
        category = category,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}

@Serializable
data class ExpenseShareRecord(
    @SerialName("expense_id") val expenseId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("amount_cents") val amountCents: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
    @SerialName("server_updated_at") val serverUpdatedAt: String,
) {
    fun toEntity(): ExpenseShare = ExpenseShare(
        expenseId = expenseId,
        userId = userId,
        amountCents = amountCents,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}

fun Expense.toDto(): ExpenseDto = ExpenseDto(
    id = id,
    groupId = groupId,
    description = description,
    amountCents = amountCents,
    paidBy = paidBy,
    isSettlement = isSettlement,
    originalCurrency = originalCurrency,
    originalAmountCents = originalAmountCents,
    exchangeRate = exchangeRate,
    category = category,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
)

fun ExpenseShare.toDto(): ExpenseShareDto = ExpenseShareDto(
    expenseId = expenseId,
    userId = userId,
    amountCents = amountCents,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
)
