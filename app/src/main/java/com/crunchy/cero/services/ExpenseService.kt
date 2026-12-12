package com.crunchy.cero.services

import com.crunchy.cero.data.local.SessionStore
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.Expense
import com.crunchy.cero.data.local.entity.ExpenseShare
import com.crunchy.cero.data.money.CurrencyConverter
import com.crunchy.cero.data.repository.ExpenseRepository
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.RatesRepository
import com.crunchy.cero.exceptions.InvalidExpenseException
import com.crunchy.cero.exceptions.InvalidExpenseException.Reason
import com.crunchy.cero.exceptions.NotSignedInException
import com.crunchy.cero.exceptions.RatesUnavailableException
import com.crunchy.cero.services.sync.SyncService
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class ExpenseService @Inject constructor(
    private val expenseRepository: ExpenseRepository,
    private val groupMemberRepository: GroupMemberRepository,
    private val sessionStore: SessionStore,
    private val syncService: SyncService,
    private val groupRepository: GroupRepository,
    private val ratesRepository: RatesRepository,
) {

    suspend fun addExpense(
        groupId: String,
        description: String,
        amountCents: Long,
        paidBy: String,
        sharesCents: Map<String, Long>,
        isSettlement: Boolean = false,
        expenseId: String? = null,
        currency: String? = null,
        exchangeRate: Double? = null,
        category: String? = null,
    ): Result<Expense> {
        sessionStore.currentUserId.first() ?: return Result.failure(NotSignedInException())
        val existing = expenseId?.let { expenseRepository.findExpense(it) }

        val memberIds = groupMemberRepository.getGroupMembers(groupId).first().map { it.id }.toSet()
        validate(description, amountCents, paidBy, sharesCents, memberIds)?.let {
            return Result.failure(InvalidExpenseException(it))
        }

        val groupCurrency = groupRepository.findById(groupId)?.currency ?: DEFAULT_CURRENCY
        val paidCurrency = currency ?: groupCurrency
        val rate = when {
            paidCurrency == groupCurrency -> 1.0
            exchangeRate != null -> exchangeRate.takeIf { it > 0.0 && it.isFinite() }
                ?: return Result.failure(InvalidExpenseException(InvalidExpenseException.Reason.RATE_INVALID))
            existing != null && existing.originalCurrency == paidCurrency -> existing.exchangeRate
            else -> findRate(paidCurrency, groupCurrency)
                ?: return Result.failure(RatesUnavailableException("$paidCurrency to $groupCurrency"))
        }
        val convertedCents = CurrencyConverter.convert(amountCents, rate)
        if (convertedCents <= 0) {
            return Result.failure(InvalidExpenseException(InvalidExpenseException.Reason.AMOUNT_NOT_POSITIVE))
        }
        val convertedShares = if (rate == 1.0) sharesCents else CurrencyConverter.convertShares(sharesCents, rate, convertedCents)

        val expense = existing?.copy(
            description = description.trim(),
            amountCents = convertedCents,
            paidBy = paidBy,
            originalCurrency = paidCurrency,
            originalAmountCents = amountCents,
            exchangeRate = rate,
            category = category ?: existing.category,
            isDeleted = false,
        ) ?: Expense(
            groupId = groupId,
            description = description.trim(),
            amountCents = convertedCents,
            paidBy = paidBy,
            isSettlement = isSettlement,
            originalCurrency = paidCurrency,
            originalAmountCents = amountCents,
            exchangeRate = rate,
            category = category,
        )
        val shares = convertedShares.map { (userId, cents) ->
            ExpenseShare(expenseId = expense.id, userId = userId, amountCents = cents)
        }
        val saved = expenseRepository.save(expense, shares)
        syncService.requestPush()
        return Result.success(saved)
    }

    suspend fun settleUp(groupId: String, toUserId: String, amountCents: Long): Result<Expense> {
        val me = sessionStore.currentUserId.first() ?: return Result.failure(NotSignedInException())
        return recordSettlement(groupId, payerId = me, payeeId = toUserId, amountCents = amountCents)
    }

    suspend fun markPaidToMe(groupId: String, fromUserId: String, amountCents: Long): Result<Expense> {
        val me = sessionStore.currentUserId.first() ?: return Result.failure(NotSignedInException())
        return recordSettlement(groupId, payerId = fromUserId, payeeId = me, amountCents = amountCents)
    }

    private suspend fun recordSettlement(
        groupId: String,
        payerId: String,
        payeeId: String,
        amountCents: Long,
    ): Result<Expense> {
        if (payerId == payeeId) return Result.failure(InvalidExpenseException(Reason.NOT_A_MEMBER))
        return addExpense(
            groupId = groupId,
            description = SETTLEMENT_DESCRIPTION,
            amountCents = amountCents,
            paidBy = payerId,
            sharesCents = mapOf(payeeId to amountCents),
            isSettlement = true,
        )
    }

    suspend fun deleteExpense(expenseId: String) {
        expenseRepository.delete(expenseId)
        syncService.requestPush()
    }

    suspend fun restoreExpense(expenseId: String) {
        expenseRepository.restore(expenseId)
        syncService.requestPush()
    }

    private fun validate(
        description: String,
        amountCents: Long,
        paidBy: String,
        sharesCents: Map<String, Long>,
        memberIds: Set<String>,
    ): Reason? = when {
        description.isBlank() -> Reason.DESCRIPTION_BLANK
        amountCents <= 0 -> Reason.AMOUNT_NOT_POSITIVE
        sharesCents.isEmpty() -> Reason.NO_ONE_IN_SPLIT
        sharesCents.values.any { it < 0 } || sharesCents.values.sum() != amountCents -> Reason.SHARES_DONT_ADD_UP
        paidBy !in memberIds || sharesCents.keys.any { it !in memberIds } -> Reason.NOT_A_MEMBER
        else -> null
    }

    private companion object {
        const val SETTLEMENT_DESCRIPTION = "Settle up"
    }

    private suspend fun findRate(from: String, to: String): Double? =
        ratesRepository.rate(from, to) ?: run {
            ratesRepository.refresh()
            ratesRepository.rate(from, to)
        }
}
