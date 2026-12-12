package com.crunchy.cero.data.repository

import com.crunchy.cero.data.local.dao.ActivityRow
import com.crunchy.cero.data.local.dao.BalanceRow
import com.crunchy.cero.data.local.dao.ExpenseDao
import com.crunchy.cero.data.local.dao.OwedRow
import com.crunchy.cero.data.local.entity.Expense
import com.crunchy.cero.data.local.entity.ExpenseShare
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepository @Inject constructor(
    private val expenseDao: ExpenseDao,
) {
    fun getForGroup(groupId: String): Flow<List<Expense>> = expenseDao.getForGroup(groupId)

    fun getSharesForGroup(groupId: String): Flow<List<ExpenseShare>> = expenseDao.getSharesForGroup(groupId)

    suspend fun save(expense: Expense, shares: List<ExpenseShare>): Expense {
        val now = System.currentTimeMillis()
        val saved = expense.copy(updatedAt = now, isSynced = false)
        expenseDao.saveWithShares(
            saved,
            shares.map { it.copy(expenseId = saved.id, updatedAt = now, isSynced = false) },
        )
        return saved
    }

    suspend fun getUnsyncedExpenses(): List<Expense> = expenseDao.getUnsyncedExpenses()

    suspend fun getUnsyncedShares(): List<ExpenseShare> = expenseDao.getUnsyncedShares()

    suspend fun markSyncedIfUnchanged(expense: Expense) =
        expenseDao.markExpenseSyncedIfUnchanged(expense.id, expense.updatedAt)

    suspend fun markSyncedIfUnchanged(share: ExpenseShare) =
        expenseDao.markShareSyncedIfUnchanged(share.expenseId, share.userId, share.updatedAt)

    suspend fun existingExpenseIds(ids: List<String>): Set<String> =
        if (ids.isEmpty()) emptySet() else expenseDao.existingExpenseIds(ids).toSet()

    suspend fun saveExpensesFromServer(expenses: List<Expense>) = expenseDao.upsertExpensesFromServer(expenses)

    suspend fun saveSharesFromServer(shares: List<ExpenseShare>) = expenseDao.upsertSharesFromServer(shares)

    fun getActivity(me: String, limit: Int): Flow<List<ActivityRow>> = expenseDao.getActivity(me, limit)

    fun getLatestActivityFromOthers(me: String): Flow<Long?> = expenseDao.getLatestActivityFromOthers(me)

    fun getMyBalances(me: String): Flow<List<BalanceRow>> = expenseDao.getMyBalances(me)

    fun getGroupOwed(groupId: String): Flow<List<OwedRow>> = expenseDao.getGroupOwed(groupId)

    suspend fun delete(expenseId: String) = expenseDao.softDeleteWithShares(expenseId, System.currentTimeMillis())

    suspend fun restore(expenseId: String) = expenseDao.restoreWithShares(expenseId, System.currentTimeMillis())

    suspend fun findExpense(id: String): Expense? = expenseDao.findExpense(id)

    suspend fun findActiveShares(expenseId: String): List<ExpenseShare> =
        expenseDao.findShares(expenseId).filter { !it.isDeleted }
}
