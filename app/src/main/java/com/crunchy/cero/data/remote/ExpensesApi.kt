package com.crunchy.cero.data.remote

interface ExpensesApi {
    suspend fun upsertExpense(expense: ExpenseDto)
    suspend fun upsertShare(share: ExpenseShareDto)
    suspend fun expensesChangedSince(cursor: String?, limit: Long): List<ExpenseRecord>
    suspend fun sharesChangedSince(cursor: String?, limit: Long): List<ExpenseShareRecord>
    suspend fun expensesByIds(ids: List<String>): List<ExpenseRecord>
}
