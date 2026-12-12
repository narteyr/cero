package com.crunchy.cero.services

import com.crunchy.cero.data.local.SessionStore
import com.crunchy.cero.data.local.dao.OwedRow
import com.crunchy.cero.data.repository.ExpenseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class Debt(
    val fromId: String,
    val toId: String,
    val cents: Long,
)

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class BalanceService @Inject constructor(
    private val expenseRepository: ExpenseRepository,
    private val sessionStore: SessionStore,
) {

    fun myNetByGroup(): Flow<Map<String, Long>> =
        sessionStore.currentUserId.flatMapLatest { me ->
            if (me == null) flowOf(emptyMap())
            else expenseRepository.getMyBalances(me).map { rows ->
                rows.groupBy { it.groupId }.mapValues { (_, groupRows) -> groupRows.sumOf { it.cents } }
            }
        }

    fun groupDebts(groupId: String): Flow<List<Debt>> =
        expenseRepository.getGroupOwed(groupId).map(::netPairs)

    private fun netPairs(rows: List<OwedRow>): List<Debt> {
        val owed = rows.associate { (it.fromId to it.toId) to it.cents }
        val pairs = rows.map { listOf(it.fromId, it.toId).sorted() }.distinct()
        return pairs.mapNotNull { (a, b) ->
            val net = (owed[a to b] ?: 0L) - (owed[b to a] ?: 0L)
            when {
                net > 0 -> Debt(fromId = a, toId = b, cents = net)
                net < 0 -> Debt(fromId = b, toId = a, cents = -net)
                else -> null
            }
        }.sortedByDescending { it.cents }
    }
}
