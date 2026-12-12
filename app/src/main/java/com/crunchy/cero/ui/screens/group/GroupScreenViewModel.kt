package com.crunchy.cero.ui.screens.group

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.Expense
import com.crunchy.cero.data.local.entity.ExpenseShare
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.repository.ExpenseRepository
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.services.BalanceService
import com.crunchy.cero.services.Debt
import com.crunchy.cero.services.ExpenseService
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.category.CategoryResolver
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.category.KeywordClassifier
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroupMember(
    val id: String,
    val name: String,
    val avatar: UserAvatar,
    val isYou: Boolean = false,
)

data class GroupSettlement(
    val id: String,
    val from: GroupMember,
    val to: GroupMember,
    val amountCents: Long,
)

data class GroupShare(
    val member: GroupMember,
    val amountCents: Long,
)

data class GroupExpense(
    val id: String,
    val title: String,
    val paidBy: GroupMember,
    val splitCount: Int,
    val totalCents: Long,
    val yourShareCents: Long,
    val shares: List<GroupShare> = emptyList(),
    val original: OriginalAmount? = null,
    val category: ExpenseCategory = ExpenseCategory.General,
)

data class OriginalAmount(
    val currency: String,
    val cents: Long,
    val rate: Double,
)

data class GroupPayment(
    val id: String,
    val from: GroupMember,
    val to: GroupMember,
    val amountCents: Long,
)

sealed interface GroupPrompt {
    data class MarkPaid(val settlement: GroupSettlement) : GroupPrompt
    data class ExpenseDetail(val expense: GroupExpense) : GroupPrompt
    data class DeleteExpense(val expense: GroupExpense) : GroupPrompt
    data class DeletePayment(val payment: GroupPayment) : GroupPrompt
}

sealed interface GroupUndo {
    val expenseId: String

    data class PaymentRecorded(override val expenseId: String) : GroupUndo
    data class ExpenseDeleted(override val expenseId: String) : GroupUndo
    data class PaymentDeleted(override val expenseId: String) : GroupUndo
}

data class GroupUiState(
    val id: String,
    val name: String,
    val members: List<GroupMember>,
    val settlements: List<GroupSettlement>,
    val expenses: List<GroupExpense>,
    val remindersSent: Boolean = false,
    val prompt: GroupPrompt? = null,
    val undo: GroupUndo? = null,
    val payments: List<GroupPayment> = emptyList(),
    val currency: String = DEFAULT_CURRENCY,
    val isLoaded: Boolean = true,
) {
    val netCents: Long
        get() = settlements.sumOf {
            when {
                it.to.isYou -> it.amountCents
                it.from.isYou -> -it.amountCents
                else -> 0L
            }
        }

    val totalSpentCents: Long get() = expenses.sumOf { it.totalCents }
}

private val You = GroupMember("me", "You", UserAvatar(AvatarAnimal.Fox), isYou = true)
private val Ama = GroupMember("ama", "Ama", UserAvatar(AvatarAnimal.Cat))
private val Yaw = GroupMember("yaw", "Yaw", UserAvatar(AvatarAnimal.Bear))

val SampleGroupUiState = GroupUiState(
    id = "lisbon",
    name = "Lisbon trip",
    members = listOf(You, Ama, Yaw),
    settlements = listOf(
        GroupSettlement("s1", from = Ama, to = You, amountCents = 6_600),
        GroupSettlement("s2", from = Yaw, to = You, amountCents = 3_000),
    ),
    expenses = listOf(
        GroupExpense("e1", "Dinner at Ramiro", paidBy = You, splitCount = 3, totalCents = 14_400, yourShareCents = 9_600),
        GroupExpense("e2", "Airport taxi", paidBy = Yaw, splitCount = 3, totalCents = 3_600, yourShareCents = -1_200),
        GroupExpense("e3", "Pastéis de Belém", paidBy = You, splitCount = 3, totalCents = 1_800, yourShareCents = 1_200),
    ),
)

private data class GroupScreenLocal(
    val remindersSent: Boolean = false,
    val prompt: GroupPrompt? = null,
    val undo: GroupUndo? = null,
    val inferredCategories: Map<String, ExpenseCategory> = emptyMap(),
)

private data class GroupLedger(
    val expenses: List<Expense>,
    val shares: List<ExpenseShare>,
    val debts: List<Debt>,
    val users: List<User>,
)

@HiltViewModel(assistedFactory = GroupScreenViewModel.Factory::class)
class GroupScreenViewModel @AssistedInject constructor(
    @Assisted private val groupId: String,
    userService: UserService,
    userRepository: UserRepository,
    groupRepository: GroupRepository,
    groupMemberRepository: GroupMemberRepository,
    private val expenseRepository: ExpenseRepository,
    balanceService: BalanceService,
    private val expenseService: ExpenseService,
    private val categoryResolver: CategoryResolver,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(groupId: String): GroupScreenViewModel
    }

    private val local = MutableStateFlow(GroupScreenLocal())

    private val ledger = combine(
        expenseRepository.getForGroup(groupId),
        expenseRepository.getSharesForGroup(groupId),
        balanceService.groupDebts(groupId),
        userRepository.getAll(),
        ::GroupLedger,
    )

    val uiState: StateFlow<GroupUiState> = combine(
        groupRepository.getById(groupId),
        groupMemberRepository.getGroupMembers(groupId),
        userService.currentUser(),
        local,
        ledger,
    ) { group, users, me, local, ledger ->
        val myId = me?.id
        fun User.toMember() = GroupMember(
            id = id,
            name = userName,
            avatar = userAvatar,
            isYou = id == myId,
        )
        val people = ledger.users.associate { it.id to it.toMember() }
        val sharesByExpense = ledger.shares.groupBy { it.expenseId }
        val currency = group?.currency ?: DEFAULT_CURRENCY

        GroupUiState(
            currency = currency,
            id = groupId,
            name = if (group?.isDirect == true) {
                users.firstOrNull { it.id != myId }?.userName.orEmpty()
            } else {
                group?.name.orEmpty()
            },
            members = users.sortedByDescending { it.id == myId }.map { it.toMember() },
            settlements = ledger.debts.mapNotNull { debt ->
                val from = people[debt.fromId] ?: return@mapNotNull null
                val to = people[debt.toId] ?: return@mapNotNull null
                GroupSettlement(id = "${debt.fromId}:${debt.toId}", from = from, to = to, amountCents = debt.cents)
            },
            expenses = ledger.expenses
                .filter { !it.isSettlement }
                .mapNotNull { expense ->
                    val paidBy = people[expense.paidBy] ?: return@mapNotNull null
                    val shares = sharesByExpense[expense.id].orEmpty()
                    val myShare = shares.find { it.userId == myId }?.amountCents ?: 0L
                    val iPaid = if (expense.paidBy == myId) expense.amountCents else 0L
                    GroupExpense(
                        id = expense.id,
                        title = expense.description,
                        paidBy = paidBy,
                        splitCount = shares.size,
                        totalCents = expense.amountCents,
                        yourShareCents = iPaid - myShare,
                        shares = shares
                            .mapNotNull { share -> people[share.userId]?.let { GroupShare(it, share.amountCents) } }
                            .sortedByDescending { it.member.isYou },
                        original = if (expense.originalCurrency == currency) null
                        else OriginalAmount(expense.originalCurrency, expense.originalAmountCents, expense.exchangeRate),
                        category = categoryResolver.stored(expense.category)
                            ?: local.inferredCategories[expense.description]
                            ?: KeywordClassifier.classify(expense.description),
                    )
                },
            payments = ledger.expenses
                .filter { it.isSettlement }
                .mapNotNull { payment ->
                    val from = people[payment.paidBy] ?: return@mapNotNull null
                    val toId = sharesByExpense[payment.id].orEmpty().firstOrNull()?.userId ?: return@mapNotNull null
                    val to = people[toId] ?: return@mapNotNull null
                    GroupPayment(id = payment.id, from = from, to = to, amountCents = payment.amountCents)
                },
            remindersSent = local.remindersSent,
            prompt = local.prompt,
            undo = local.undo,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroupUiState(id = groupId, name = "", members = emptyList(), settlements = emptyList(), expenses = emptyList(), isLoaded = false),
    )

    init {
        viewModelScope.launch {
            expenseRepository.getForGroup(groupId).collectLatest { expenses ->
                val pending = expenses
                    .filter { !it.isSettlement && it.category == null }
                    .map { it.description }
                    .distinct()
                    .filter { it !in local.value.inferredCategories }
                pending.forEach { description ->
                    val category = categoryResolver.suggest(groupId, description)
                    local.update { it.copy(inferredCategories = it.inferredCategories + (description to category)) }
                }
            }
        }
    }

    fun remindEveryone() {
        local.update { it.copy(remindersSent = true) }
    }

    fun requestMarkPaid(settlement: GroupSettlement) {
        if (settlement.to.isYou) local.update { it.copy(prompt = GroupPrompt.MarkPaid(settlement)) }
    }

    fun openExpense(expense: GroupExpense) {
        local.update { it.copy(prompt = GroupPrompt.ExpenseDetail(expense)) }
    }

    fun requestDelete(expense: GroupExpense) {
        local.update { it.copy(prompt = GroupPrompt.DeleteExpense(expense)) }
    }

    fun requestDeletePayment(payment: GroupPayment) {
        local.update { it.copy(prompt = GroupPrompt.DeletePayment(payment)) }
    }

    fun dismissPrompt() {
        local.update { it.copy(prompt = null) }
    }

    fun confirmPrompt() {
        val prompt = local.value.prompt ?: return
        local.update { it.copy(prompt = null) }
        viewModelScope.launch {
            when (prompt) {
                is GroupPrompt.MarkPaid -> {
                    val settlement = prompt.settlement
                    expenseService.markPaidToMe(groupId, settlement.from.id, settlement.amountCents)
                        .onSuccess { expense -> showUndo(GroupUndo.PaymentRecorded(expense.id)) }
                }
                is GroupPrompt.DeleteExpense -> {
                    expenseService.deleteExpense(prompt.expense.id)
                    showUndo(GroupUndo.ExpenseDeleted(prompt.expense.id))
                }
                is GroupPrompt.DeletePayment -> {
                    expenseService.deleteExpense(prompt.payment.id)
                    showUndo(GroupUndo.PaymentDeleted(prompt.payment.id))
                }
                is GroupPrompt.ExpenseDetail -> Unit
            }
        }
    }

    fun undo() {
        val undo = local.value.undo ?: return
        local.update { it.copy(undo = null) }
        viewModelScope.launch {
            when (undo) {
                is GroupUndo.PaymentRecorded -> expenseService.deleteExpense(undo.expenseId)
                is GroupUndo.ExpenseDeleted -> expenseService.restoreExpense(undo.expenseId)
                is GroupUndo.PaymentDeleted -> expenseService.restoreExpense(undo.expenseId)
            }
        }
    }

    fun dismissUndo() {
        local.update { it.copy(undo = null) }
    }

    private fun showUndo(undo: GroupUndo) {
        local.update { it.copy(undo = undo) }
    }
}
