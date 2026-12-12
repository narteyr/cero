package com.crunchy.cero.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import javax.inject.Inject

class ExpensesApiImpl @Inject constructor(private val supabase: SupabaseClient) : ExpensesApi {

    override suspend fun upsertExpense(expense: ExpenseDto) {
        supabase.from("expenses").upsert(expense) {
            onConflict = "id"
            defaultToNull = false
        }
    }

    override suspend fun upsertShare(share: ExpenseShareDto) {
        supabase.from("expense_shares").upsert(share) {
            onConflict = "expense_id,user_id"
            defaultToNull = false
        }
    }

    override suspend fun expensesChangedSince(cursor: String?, limit: Long): List<ExpenseRecord> =
        supabase.from("expenses").select(Columns.list(EXPENSE_COLUMNS)) {
            if (cursor != null) filter { gt("server_updated_at", cursor) }
            order("server_updated_at", Order.ASCENDING)
            limit(limit)
        }.decodeList<ExpenseRecord>()

    override suspend fun sharesChangedSince(cursor: String?, limit: Long): List<ExpenseShareRecord> =
        supabase.from("expense_shares").select(Columns.list(SHARE_COLUMNS)) {
            if (cursor != null) filter { gt("server_updated_at", cursor) }
            order("server_updated_at", Order.ASCENDING)
            limit(limit)
        }.decodeList<ExpenseShareRecord>()

    override suspend fun expensesByIds(ids: List<String>): List<ExpenseRecord> {
        if (ids.isEmpty()) return emptyList()
        return supabase.from("expenses").select(Columns.list(EXPENSE_COLUMNS)) {
            filter { isIn("id", ids) }
        }.decodeList<ExpenseRecord>()
    }

    private companion object {
        val EXPENSE_COLUMNS = listOf(
            "id", "group_id", "description", "amount_cents", "paid_by", "is_settlement",
            "original_currency", "original_amount_cents", "exchange_rate", "category",
            "created_at", "updated_at", "is_deleted", "server_updated_at",
        )
        val SHARE_COLUMNS = listOf("expense_id", "user_id", "amount_cents", "updated_at", "is_deleted", "server_updated_at")
    }
}
