package com.crunchy.cero.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.crunchy.cero.data.local.entity.Expense
import com.crunchy.cero.data.local.entity.ExpenseShare
import kotlinx.coroutines.flow.Flow

data class BalanceRow(
    val groupId: String,
    val otherId: String,
    val cents: Long,
)

data class OwedRow(
    val fromId: String,
    val toId: String,
    val cents: Long,
)

data class ActivityRow(
    val id: String,
    val groupId: String,
    val groupName: String,
    val isDirect: Boolean,
    val currency: String,
    val description: String,
    val amountCents: Long,
    val paidBy: String,
    val isSettlement: Boolean,
    val category: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val myShareCents: Long,
    val counterpartId: String?,
)

@Dao
interface ExpenseDao {

    @Query("""
        SELECT Expenses.id AS id, Expenses.groupId AS groupId, UserGroup.name AS groupName,
            UserGroup.isDirect AS isDirect, UserGroup.currency AS currency,
            Expenses.description AS description, Expenses.amountCents AS amountCents, Expenses.paidBy AS paidBy,
            Expenses.isSettlement AS isSettlement, Expenses.category AS category,
            Expenses.createdAt AS createdAt, Expenses.updatedAt AS updatedAt, Expenses.isDeleted AS isDeleted,
            COALESCE((
                SELECT SUM(share.amountCents) FROM ExpenseShares AS share
                WHERE share.expenseId = Expenses.id AND share.userId = :me
                    AND (share.isDeleted = 0 OR Expenses.isDeleted = 1)
            ), 0) AS myShareCents,
            (
                SELECT share.userId FROM ExpenseShares AS share
                WHERE share.expenseId = Expenses.id AND share.userId != Expenses.paidBy
                ORDER BY share.isDeleted LIMIT 1
            ) AS counterpartId
        FROM Expenses
        INNER JOIN UserGroup ON UserGroup.id = Expenses.groupId
        WHERE UserGroup.isDeleted = 0 AND EXISTS (
            SELECT 1 FROM GroupMembers AS member
            WHERE member.groupId = Expenses.groupId AND member.userId = :me AND member.isDeleted = 0
        )
        ORDER BY MAX(Expenses.createdAt, Expenses.updatedAt) DESC
        LIMIT :limit
    """)
    fun getActivity(me: String, limit: Int): Flow<List<ActivityRow>>

    @Query("""
        SELECT MAX(MAX(Expenses.createdAt, Expenses.updatedAt)) FROM Expenses
        INNER JOIN UserGroup ON UserGroup.id = Expenses.groupId
        WHERE Expenses.paidBy != :me AND UserGroup.isDeleted = 0 AND EXISTS (
            SELECT 1 FROM GroupMembers AS member
            WHERE member.groupId = Expenses.groupId AND member.userId = :me AND member.isDeleted = 0
        )
    """)
    fun getLatestActivityFromOthers(me: String): Flow<Long?>

    @Query("""
        SELECT groupId, otherId, SUM(cents) AS cents FROM (
            SELECT Expenses.groupId AS groupId, ExpenseShares.userId AS otherId, ExpenseShares.amountCents AS cents
            FROM ExpenseShares
            INNER JOIN Expenses ON Expenses.id = ExpenseShares.expenseId
            WHERE Expenses.paidBy = :me AND ExpenseShares.userId != :me
                AND Expenses.isDeleted = 0 AND ExpenseShares.isDeleted = 0
            UNION ALL
            SELECT Expenses.groupId AS groupId, Expenses.paidBy AS otherId, -ExpenseShares.amountCents AS cents
            FROM ExpenseShares
            INNER JOIN Expenses ON Expenses.id = ExpenseShares.expenseId
            WHERE ExpenseShares.userId = :me AND Expenses.paidBy != :me
                AND Expenses.isDeleted = 0 AND ExpenseShares.isDeleted = 0
        )
        GROUP BY groupId, otherId
    """)
    fun getMyBalances(me: String): Flow<List<BalanceRow>>

    @Query("""
        SELECT ExpenseShares.userId AS fromId, Expenses.paidBy AS toId, SUM(ExpenseShares.amountCents) AS cents
        FROM ExpenseShares
        INNER JOIN Expenses ON Expenses.id = ExpenseShares.expenseId
        WHERE Expenses.groupId = :groupId AND ExpenseShares.userId != Expenses.paidBy
            AND Expenses.isDeleted = 0 AND ExpenseShares.isDeleted = 0
        GROUP BY ExpenseShares.userId, Expenses.paidBy
    """)
    fun getGroupOwed(groupId: String): Flow<List<OwedRow>>
    @Upsert
    suspend fun upsertExpense(expense: Expense)

    @Upsert
    suspend fun upsertShares(shares: List<ExpenseShare>)

    @Query("SELECT * FROM ExpenseShares WHERE expenseId = :expenseId")
    suspend fun findShares(expenseId: String): List<ExpenseShare>

    @Transaction
    suspend fun saveWithShares(expense: Expense, shares: List<ExpenseShare>) {
        val keptUserIds = shares.map { it.userId }.toSet()
        val removed = findShares(expense.id)
            .filter { it.userId !in keptUserIds && !it.isDeleted }
            .map { it.copy(isDeleted = true, updatedAt = expense.updatedAt, isSynced = false) }
        upsertExpense(expense)
        upsertShares(shares + removed)
    }

    @Query("SELECT * FROM Expenses WHERE id = :id AND isDeleted = 0")
    fun getById(id: String): Flow<Expense?>

    @Query("SELECT * FROM Expenses WHERE groupId = :groupId AND isDeleted = 0 ORDER BY createdAt DESC")
    fun getForGroup(groupId: String): Flow<List<Expense>>

    @Query("""
        SELECT ExpenseShares.* FROM ExpenseShares
        INNER JOIN Expenses ON Expenses.id = ExpenseShares.expenseId
        WHERE Expenses.groupId = :groupId AND Expenses.isDeleted = 0 AND ExpenseShares.isDeleted = 0
    """)
    fun getSharesForGroup(groupId: String): Flow<List<ExpenseShare>>

    @Query("SELECT * FROM Expenses WHERE isSynced = 0")
    suspend fun getUnsyncedExpenses(): List<Expense>

    @Query("SELECT * FROM ExpenseShares WHERE isSynced = 0")
    suspend fun getUnsyncedShares(): List<ExpenseShare>

    @Query("UPDATE Expenses SET isSynced = 1 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markExpenseSyncedIfUnchanged(id: String, updatedAt: Long)

    @Query("UPDATE ExpenseShares SET isSynced = 1 WHERE expenseId = :expenseId AND userId = :userId AND updatedAt = :updatedAt")
    suspend fun markShareSyncedIfUnchanged(expenseId: String, userId: String, updatedAt: Long)

    @Query("SELECT id FROM Expenses WHERE id IN (:ids)")
    suspend fun existingExpenseIds(ids: List<String>): List<String>

    @Query("SELECT * FROM Expenses WHERE id = :id")
    suspend fun findExpense(id: String): Expense?

    @Query("""
        SELECT description, category FROM Expenses
        WHERE groupId = :groupId AND category IS NOT NULL AND isDeleted = 0 AND isSettlement = 0
        ORDER BY updatedAt DESC
    """)
    suspend fun categorizedDescriptions(groupId: String): List<DescriptionCategory>

    @Query("SELECT * FROM ExpenseShares WHERE expenseId = :expenseId AND userId = :userId")
    suspend fun findShare(expenseId: String, userId: String): ExpenseShare?

    @Transaction
    suspend fun upsertExpensesFromServer(expenses: List<Expense>) {
        expenses.forEach { incoming ->
            val local = findExpense(incoming.id)
            if (local == null || local.isSynced || local.updatedAt <= incoming.updatedAt) upsertExpense(incoming)
        }
    }

    @Transaction
    suspend fun upsertSharesFromServer(shares: List<ExpenseShare>) {
        val accepted = shares.filter { incoming ->
            val local = findShare(incoming.expenseId, incoming.userId)
            local == null || local.isSynced || local.updatedAt <= incoming.updatedAt
        }
        upsertShares(accepted)
    }

    @Query("UPDATE Expenses SET isDeleted = 1, isSynced = 0, updatedAt = :now WHERE id = :id")
    suspend fun softDeleteExpense(id: String, now: Long)

    @Query("UPDATE ExpenseShares SET isDeleted = 1, isSynced = 0, updatedAt = :now WHERE expenseId = :id")
    suspend fun softDeleteShares(id: String, now: Long)

    @Transaction
    suspend fun softDeleteWithShares(id: String, now: Long) {
        softDeleteExpense(id, now)
        softDeleteShares(id, now)
    }

    @Query("UPDATE Expenses SET isDeleted = 0, isSynced = 0, updatedAt = :now WHERE id = :id")
    suspend fun undeleteExpense(id: String, now: Long)

    @Query("""
        UPDATE ExpenseShares SET isDeleted = 0, isSynced = 0, updatedAt = :now
        WHERE expenseId = :id AND isDeleted = 1 AND updatedAt = :deletedAt
    """)
    suspend fun undeleteShares(id: String, deletedAt: Long, now: Long)

    @Transaction
    suspend fun restoreWithShares(id: String, now: Long) {
        val expense = findExpense(id) ?: return
        if (!expense.isDeleted) return
        undeleteShares(id, deletedAt = expense.updatedAt, now = now)
        undeleteExpense(id, now)
    }
}

data class DescriptionCategory(val description: String, val category: String)
