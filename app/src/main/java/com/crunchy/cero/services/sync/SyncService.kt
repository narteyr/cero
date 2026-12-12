package com.crunchy.cero.services.sync

import android.util.Log
import com.crunchy.cero.data.local.AppDatabase
import com.crunchy.cero.data.local.SessionStore
import com.crunchy.cero.data.local.SyncCursorStore
import com.crunchy.cero.data.local.SyncTable
import com.crunchy.cero.data.remote.ExpenseRecord
import com.crunchy.cero.data.remote.ExpensesApi
import com.crunchy.cero.data.remote.GroupsApi
import com.crunchy.cero.data.remote.PaymentHandlesApi
import com.crunchy.cero.data.remote.UsersApi
import com.crunchy.cero.data.remote.toDto
import com.crunchy.cero.data.repository.ExpenseRepository
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.PaymentHandleRepository
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.di.ApplicationScope
import com.crunchy.cero.exceptions.NotSignedInException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val at: Long, val changesPushed: Int) : SyncStatus
    data object Offline : SyncStatus
    data class Failed(val error: Throwable) : SyncStatus
}

@Singleton
class SyncService @Inject constructor(
    private val sessionStore: SessionStore,
    private val userRepository: UserRepository,
    private val groupRepository: GroupRepository,
    private val groupMemberRepository: GroupMemberRepository,
    private val usersApi: UsersApi,
    private val groupsApi: GroupsApi,
    private val expenseRepository: ExpenseRepository,
    private val expensesApi: ExpensesApi,
    private val paymentHandleRepository: PaymentHandleRepository,
    private val paymentHandlesApi: PaymentHandlesApi,
    private val cursorStore: SyncCursorStore,
    private val database: AppDatabase,
    private val pushScheduler: PushScheduler,
    @ApplicationScope private val scope: CoroutineScope,
) {

    private val mutex = Mutex()

    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    @Volatile
    var lastSyncedAt: Long = 0L
        private set

    fun requestPush() {
        scope.launch {
            if (push().exceptionOrNull().isNetworkError()) pushScheduler.schedule()
        }
    }

    fun requestSync() {
        scope.launch { sync() }
    }

    suspend fun sync(): Result<Unit> {
        _status.value = SyncStatus.Syncing
        val pushed = push()
        if (pushed.exceptionOrNull().isNetworkError()) {
            pushScheduler.schedule()
        }
        val pulled = pull()
        val result = if (pushed.isFailure) pushed.map { } else pulled
        _status.value = result.fold(
            onSuccess = {
                lastSyncedAt = System.currentTimeMillis()
                SyncStatus.Synced(lastSyncedAt, pushed.getOrDefault(0))
            },
            onFailure = { error ->
                when {
                    error.isNetworkError() -> SyncStatus.Offline
                    error is NotSignedInException -> SyncStatus.Idle
                    else -> SyncStatus.Failed(error)
                }
            },
        )
        return result
    }

    suspend fun wipeLocalData() = mutex.withLock {
        pushScheduler.cancel()
        withContext(Dispatchers.IO) { database.clearAllTables() }
        cursorStore.clear()
        lastSyncedAt = 0L
        _status.value = SyncStatus.Idle
    }

    suspend fun pull(): Result<Unit> = mutex.withLock {
        val me = sessionStore.currentUserId.first() ?: return@withLock Result.failure(NotSignedInException())
        try {
            pullGroups(me)
            pullMembers(me)
            pullExpenses(me)
            pullShares(me)
            pullHandles(me)
            refreshProfiles()
            Result.success(Unit)
        } catch (e: RestException) {
            Log.w(TAG, "pull rejected: ${e.message}")
            Result.failure(e)
        } catch (e: HttpRequestException) {
            Log.i(TAG, "pull stopped, offline")
            Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            Log.i(TAG, "pull stopped, timeout")
            Result.failure(e)
        }
    }

    private suspend fun pullGroups(me: String) {
        var cursor = cursorStore.get(me, SyncTable.GROUPS)
        while (true) {
            val page = groupsApi.groupsChangedSince(cursor, PAGE_SIZE)
            if (page.isEmpty()) return
            groupRepository.saveFromServer(page.map { it.toEntity() })
            cursor = page.last().serverUpdatedAt
            cursorStore.set(me, SyncTable.GROUPS, cursor)
            if (page.size < PAGE_SIZE) return
        }
    }

    private suspend fun pullMembers(me: String) {
        var cursor = cursorStore.get(me, SyncTable.GROUP_MEMBERS)
        while (true) {
            val page = groupsApi.membersChangedSince(cursor, PAGE_SIZE)
            if (page.isEmpty()) return

            val groupIds = page.map { it.groupId }.distinct()
            val missingGroupIds = groupIds - groupRepository.existingIds(groupIds)
            groupRepository.saveFromServer(groupsApi.groupsByIds(missingGroupIds).map { it.toEntity() })

            val users = usersApi.usersByIds(page.map { it.userId }.distinct())
            userRepository.saveAllFromServer(users)

            val knownGroups = groupRepository.existingIds(groupIds)
            val knownUsers = users.map { it.id }.toSet()
            groupMemberRepository.saveFromServer(
                page.filter { it.groupId in knownGroups && it.userId in knownUsers }.map { it.toEntity() }
            )

            cursor = page.last().serverUpdatedAt
            cursorStore.set(me, SyncTable.GROUP_MEMBERS, cursor)
            if (page.size < PAGE_SIZE) return
        }
    }

    suspend fun push(): Result<Int> = mutex.withLock {
        val me = sessionStore.currentUserId.first() ?: return@withLock Result.failure(NotSignedInException())
        try {
            var pushed = pushMe(me)
            pushed += pushGroups()
            pushMembers(me)
            pushed += pushExpenses()
            pushShares()
            pushed += pushHandles(me)
            Result.success(pushed)
        } catch (e: HttpRequestException) {
            Log.i(TAG, "push stopped, offline")
            Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            Log.i(TAG, "push stopped, timeout")
            Result.failure(e)
        }
    }

    private suspend fun pushMe(me: String): Int =
        userRepository.getUnsynced()
            .filter { it.id == me }
            .count { user ->
                try {
                    usersApi.updateProfile(user.id, user.avatar, user.updatedAt)
                    userRepository.markSyncedIfUnchanged(user)
                    true
                } catch (e: RestException) {
                    Log.w(TAG, "user ${user.id} rejected: ${e.message}")
                    false
                }
            }

    private suspend fun pushGroups(): Int =
        groupRepository.getUnsynced().count { group ->
            try {
                groupsApi.upsertGroup(group.toDto())
                groupRepository.markSyncedIfUnchanged(group)
                true
            } catch (e: RestException) {
                Log.w(TAG, "group ${group.id} rejected: ${e.message}")
                false
            }
        }

    private suspend fun pushMembers(me: String) {
        groupMemberRepository.getUnsynced()
            .sortedBy { it.userId != me }
            .forEach { member ->
                try {
                    groupsApi.upsertMember(member.toDto())
                    groupMemberRepository.markSyncedIfUnchanged(member)
                } catch (e: RestException) {
                    Log.w(TAG, "member ${member.groupId}/${member.userId} rejected: ${e.message}")
                }
            }
    }

    private suspend fun pushExpenses(): Int =
        expenseRepository.getUnsyncedExpenses().count { expense ->
            try {
                expensesApi.upsertExpense(expense.toDto())
                expenseRepository.markSyncedIfUnchanged(expense)
                true
            } catch (e: RestException) {
                Log.w(TAG, "expense ${expense.id} rejected: ${e.message}")
                false
            }
        }

    private suspend fun pushShares() {
        expenseRepository.getUnsyncedShares().forEach { share ->
            try {
                expensesApi.upsertShare(share.toDto())
                expenseRepository.markSyncedIfUnchanged(share)
            } catch (e: RestException) {
                Log.w(TAG, "share ${share.expenseId}/${share.userId} rejected: ${e.message}")
            }
        }
    }

    private suspend fun pushHandles(me: String): Int =
        paymentHandleRepository.getUnsynced()
            .filter { it.userId == me }
            .count { handle ->
                try {
                    paymentHandlesApi.upsert(handle.toDto())
                    paymentHandleRepository.markSyncedIfUnchanged(handle)
                    true
                } catch (e: RestException) {
                    Log.w(TAG, "handle ${handle.methodId} rejected: ${e.message}")
                    false
                }
            }

    private suspend fun pullHandles(me: String) {
        val records = try {
            paymentHandlesApi.visibleHandles(HANDLE_LIMIT)
        } catch (e: RestException) {
            Log.w(TAG, "handles rejected: ${e.message}")
            return
        }
        val knownUsers = ensureUsers(records.map { it.userId })
        paymentHandleRepository.replaceFromServer(
            me,
            records.filter { it.userId in knownUsers }.map { it.toEntity() },
        )
    }

    private suspend fun pullExpenses(me: String) {
        var cursor = cursorStore.get(me, SyncTable.EXPENSES)
        while (true) {
            val page = expensesApi.expensesChangedSince(cursor, PAGE_SIZE)
            if (page.isEmpty()) return
            saveExpenses(page)
            cursor = page.last().serverUpdatedAt
            cursorStore.set(me, SyncTable.EXPENSES, cursor)
            if (page.size < PAGE_SIZE) return
        }
    }

    private suspend fun pullShares(me: String) {
        var cursor = cursorStore.get(me, SyncTable.EXPENSE_SHARES)
        while (true) {
            val page = expensesApi.sharesChangedSince(cursor, PAGE_SIZE)
            if (page.isEmpty()) return

            val expenseIds = page.map { it.expenseId }.distinct()
            val missingExpenseIds = expenseIds - expenseRepository.existingExpenseIds(expenseIds)
            saveExpenses(expensesApi.expensesByIds(missingExpenseIds))

            val knownExpenses = expenseRepository.existingExpenseIds(expenseIds)
            val knownUsers = ensureUsers(page.map { it.userId })
            expenseRepository.saveSharesFromServer(
                page.filter { it.expenseId in knownExpenses && it.userId in knownUsers }.map { it.toEntity() }
            )

            cursor = page.last().serverUpdatedAt
            cursorStore.set(me, SyncTable.EXPENSE_SHARES, cursor)
            if (page.size < PAGE_SIZE) return
        }
    }

    private suspend fun saveExpenses(records: List<ExpenseRecord>) {
        if (records.isEmpty()) return
        val groupIds = records.map { it.groupId }.distinct()
        val missingGroupIds = groupIds - groupRepository.existingIds(groupIds)
        groupRepository.saveFromServer(groupsApi.groupsByIds(missingGroupIds).map { it.toEntity() })

        val knownGroups = groupRepository.existingIds(groupIds)
        val knownUsers = ensureUsers(records.map { it.paidBy })
        expenseRepository.saveExpensesFromServer(
            records.filter { it.groupId in knownGroups && it.paidBy in knownUsers }.map { it.toEntity() }
        )
    }

    private suspend fun refreshProfiles() {
        userRepository.allIds().chunked(PAGE_SIZE.toInt()).forEach { ids ->
            userRepository.saveAllFromServer(usersApi.usersByIds(ids))
        }
    }

    private suspend fun ensureUsers(ids: List<String>): Set<String> {
        val wanted = ids.distinct()
        val missing = wanted - userRepository.existingIds(wanted)
        if (missing.isNotEmpty()) userRepository.saveAllFromServer(usersApi.usersByIds(missing))
        return userRepository.existingIds(wanted)
    }

    private companion object {
        const val TAG = "Sync"
        const val PAGE_SIZE = 100L
        const val HANDLE_LIMIT = 1_000L
    }
}

private fun Throwable?.isNetworkError(): Boolean =
    this is HttpRequestException || this is HttpRequestTimeoutException
