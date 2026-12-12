package com.crunchy.cero.ui.screens.addcost

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.R
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.Group
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.money.CurrencyConverter
import com.crunchy.cero.data.repository.ExpenseRepository
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.RatesRepository
import com.crunchy.cero.exceptions.toMessageRes
import com.crunchy.cero.services.ExpenseService
import com.crunchy.cero.services.GroupService
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.category.CategoryResolver
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import com.crunchy.cero.ui.screens.receipt.ReceiptHandoff
import com.crunchy.cero.ui.screens.receipt.ReceiptResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SplitMode { Equally, ByItem, Exact }

data class CostMember(
    val id: String,
    val name: String,
    val username: String,
    val avatar: UserAvatar,
    val isYou: Boolean = false,
)

data class GroupOption(
    val groupId: String,
    val title: String,
    val memberNames: List<String> = emptyList(),
    val friendAvatar: UserAvatar? = null,
) {
    val isFriend: Boolean get() = friendAvatar != null
}

data class AddCostUiState(
    val groupId: String? = null,
    val groupName: String,
    val amountCents: Long,
    val description: String,
    val payerId: String,
    val splitMode: SplitMode,
    val members: List<CostMember>,
    val includedIds: Set<String>,
    val customSharesCents: Map<String, Long>,
    @StringRes val errorRes: Int? = null,
    val isSaving: Boolean = false,
    val groupOptions: List<GroupOption> = emptyList(),
    val isPickingGroup: Boolean = false,
    val isEditing: Boolean = false,
    val focusMemberId: String? = null,
    val currency: String = DEFAULT_CURRENCY,
    val groupCurrency: String = DEFAULT_CURRENCY,
    val rate: Double? = 1.0,
    val isPickingCurrency: Boolean = false,
    val marketRate: Double? = 1.0,
    val rateText: String? = null,
    val category: ExpenseCategory = ExpenseCategory.General,
    val categoryPicked: Boolean = false,
    val isPickingCategory: Boolean = false,
) {
    val isConverted: Boolean get() = currency != groupCurrency

    val isManualRate: Boolean get() = rateText != null

    val showsRateInput: Boolean get() = isConverted && (isManualRate || marketRate == null)

    val convertedCents: Long? get() = rate?.let { CurrencyConverter.convert(amountCents, it) }

    val payer: CostMember? get() = members.find { it.id == payerId }

    val included: List<CostMember> get() = members.filter { it.id in includedIds }

    val sharesCents: Map<String, Long>
        get() = when (splitMode) {
            SplitMode.Equally -> equalShares()
            SplitMode.ByItem, SplitMode.Exact -> included.associate { it.id to (customSharesCents[it.id] ?: 0L) }
        }

    val equalShareCents: Long get() = if (included.isEmpty()) 0L else amountCents / included.size

    val remainingCents: Long
        get() = amountCents - included.sumOf { customSharesCents[it.id] ?: 0L }

    val isEvenSplit: Boolean get() = splitMode == SplitMode.Equally && included.isNotEmpty() && amountCents % included.size == 0L

    private fun equalShares(): Map<String, Long> {
        val people = included
        if (people.isEmpty()) return emptyMap()
        val base = amountCents / people.size
        val remainder = (amountCents % people.size).toInt()
        return people.mapIndexed { index, member -> member.id to base + if (index < remainder) 1L else 0L }.toMap()
    }
}

val SampleAddCostUiState = AddCostUiState(
    groupName = "Lisbon trip",
    amountCents = 14_400,
    description = "Dinner at Ramiro",
    payerId = "me",
    splitMode = SplitMode.Equally,
    members = listOf(
        CostMember("me", "Richmond", "richmond", UserAvatar(AvatarAnimal.Fox), isYou = true),
        CostMember("ama", "Ama", "ama.o", UserAvatar(AvatarAnimal.Cat)),
        CostMember("yaw", "Yaw", "yaw", UserAvatar(AvatarAnimal.Bear)),
    ),
    includedIds = setOf("me", "ama", "yaw"),
    customSharesCents = mapOf("me" to 5_400L, "ama" to 4_800L, "yaw" to 4_200L),
)

private data class AddCostForm(
    val amountCents: Long = 0,
    val description: String = "",
    val payerId: String? = null,
    val splitMode: SplitMode = SplitMode.Equally,
    val excludedIds: Set<String> = emptySet(),
    val customSharesCents: Map<String, Long> = emptyMap(),
    @StringRes val errorRes: Int? = null,
    val isSaving: Boolean = false,
    val isPickingGroup: Boolean = false,
    val focusMemberId: String? = null,
    val currency: String? = null,
    val isPickingCurrency: Boolean = false,
    val frozenRate: FrozenRate? = null,
    val rateText: String? = null,
    val category: ExpenseCategory = ExpenseCategory.General,
    val categoryPicked: Boolean = false,
    val isPickingCategory: Boolean = false,
)

private data class FrozenRate(val currency: String, val rate: Double)

private data class AddCostExtras(
    val groupOptions: List<GroupOption>,
    val ratesPerEur: Map<String, Double>,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel(assistedFactory = AddCostScreenViewModel.Factory::class)
class AddCostScreenViewModel @AssistedInject constructor(
    @Assisted("groupId") initialGroupId: String?,
    @Assisted("expenseId") private val expenseId: String?,
    userService: UserService,
    groupRepository: GroupRepository,
    groupMemberRepository: GroupMemberRepository,
    groupService: GroupService,
    private val expenseService: ExpenseService,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    private val categoryResolver: CategoryResolver,
    private val receiptHandoff: ReceiptHandoff,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("groupId") groupId: String?,
            @Assisted("expenseId") expenseId: String?,
        ): AddCostScreenViewModel
    }

    private val form = MutableStateFlow(AddCostForm(isPickingGroup = initialGroupId == null && expenseId == null))

    init {
        if (expenseId != null) loadExpense(expenseId)
        viewModelScope.launch { ratesRepository.refreshIfStale() }
    }

    private val selectedGroupId = MutableStateFlow(initialGroupId)

    private val groupId: Flow<String?> = selectedGroupId.flatMapLatest { selected ->
        if (selected != null) flowOf(selected)
        else groupRepository.getAll().map { groups -> groups.firstOrNull()?.id }
    }

    private val groupOptions: Flow<List<GroupOption>> = combine(
        groupRepository.getAll(),
        groupMemberRepository.getAllMemberNames(),
        groupService.friends(),
        userService.currentUser(),
    ) { groups, memberNames, friends, me ->
        val myId = me?.id ?: return@combine emptyList()
        val membersByGroup = memberNames.groupBy { it.groupId }
        val groupOptions = groups
            .filter { group -> membersByGroup[group.id].orEmpty().any { it.userId == myId } }
            .map { group ->
                GroupOption(
                    groupId = group.id,
                    title = group.name,
                    memberNames = membersByGroup[group.id].orEmpty().filter { it.userId != myId }.map { it.userName },
                )
            }
        val friendOptions = friends.map { friend ->
            GroupOption(
                groupId = groupService.directGroupId(myId, friend.id),
                title = friend.userName,
                friendAvatar = friend.userAvatar,
            )
        }
        groupOptions + friendOptions
    }

    private val extras: Flow<AddCostExtras> =
        combine(groupOptions, ratesRepository.observeRates()) { options, rates -> AddCostExtras(options, rates) }

    private val group: Flow<Group?> = groupId.flatMapLatest { id ->
        if (id == null) flowOf(null) else groupRepository.getById(id)
    }

    private val members: Flow<List<User>> = groupId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else groupMemberRepository.getGroupMembers(id)
    }

    val uiState: StateFlow<AddCostUiState> = combine(
        group,
        members,
        userService.currentUser(),
        form,
        extras,
    ) { group, users, me, form, extras ->
        val groupCurrency = group?.currency ?: DEFAULT_CURRENCY
        val currency = form.currency ?: groupCurrency
        val marketRate = when {
            currency == groupCurrency -> 1.0
            form.frozenRate?.currency == currency -> form.frozenRate.rate
            else -> CurrencyConverter.rate(currency, groupCurrency, extras.ratesPerEur)
        }
        val rate = if (form.rateText != null && currency != groupCurrency) parseRate(form.rateText) else marketRate
        val costMembers = users
            .sortedByDescending { it.id == me?.id }
            .map { user ->
                CostMember(
                    id = user.id,
                    name = user.userName,
                    username = user.userName,
                    avatar = user.userAvatar,
                    isYou = user.id == me?.id,
                )
            }
        AddCostUiState(
            groupId = group?.id,
            groupName = if (group?.isDirect == true) {
                costMembers.firstOrNull { !it.isYou }?.name.orEmpty()
            } else {
                group?.name.orEmpty()
            },
            amountCents = form.amountCents,
            description = form.description,
            payerId = form.payerId ?: me?.id.orEmpty(),
            splitMode = form.splitMode,
            members = costMembers,
            includedIds = costMembers.map { it.id }.toSet() - form.excludedIds,
            customSharesCents = form.customSharesCents,
            errorRes = form.errorRes,
            isSaving = form.isSaving,
            groupOptions = extras.groupOptions,
            isPickingGroup = form.isPickingGroup,
            isEditing = expenseId != null,
            focusMemberId = form.focusMemberId,
            currency = currency,
            groupCurrency = groupCurrency,
            rate = rate,
            isPickingCurrency = form.isPickingCurrency,
            marketRate = marketRate,
            rateText = form.rateText,
            category = form.category,
            categoryPicked = form.categoryPicked,
            isPickingCategory = form.isPickingCategory,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddCostUiState(
            groupName = "",
            amountCents = 0,
            description = "",
            payerId = "",
            splitMode = SplitMode.Equally,
            members = emptyList(),
            includedIds = emptySet(),
            customSharesCents = emptyMap(),
        ),
    )

    init {
        viewModelScope.launch {
            combine(
                form.map { it.description }.distinctUntilChanged().debounce(SUGGEST_DEBOUNCE_MS),
                groupId,
            ) { description, group -> description to group }
                .distinctUntilChanged()
                .collectLatest { (description, group) ->
                    if (form.value.categoryPicked) return@collectLatest
                    val suggestion = categoryResolver.suggest(group, description)
                    form.update { if (it.categoryPicked) it else it.copy(category = suggestion) }
                }
        }
    }

    fun openCategoryPicker() {
        form.update { it.copy(isPickingCategory = true) }
    }

    fun closeCategoryPicker() {
        form.update { it.copy(isPickingCategory = false) }
    }

    fun selectCategory(category: ExpenseCategory) {
        form.update { it.copy(category = category, categoryPicked = true, isPickingCategory = false) }
    }

    fun onAmountDigitsChange(digits: String) {
        val cleaned = digits.filter { it.isDigit() }.trimStart('0').take(9)
        form.update { it.copy(amountCents = cleaned.toLongOrNull() ?: 0L, errorRes = null) }
    }

    fun onDescriptionChange(description: String) {
        form.update { it.copy(description = description, errorRes = null) }
    }

    fun selectPayer(id: String) {
        form.update { it.copy(payerId = id, errorRes = null) }
    }

    fun selectSplitMode(mode: SplitMode) {
        val state = uiState.value
        form.update { current ->
            val prefill = mode == SplitMode.Exact && state.remainingCents != 0L
            current.copy(
                splitMode = mode,
                customSharesCents = if (prefill) state.copy(splitMode = SplitMode.Equally).sharesCents else current.customSharesCents,
                errorRes = null,
            )
        }
    }

    fun setExactShare(memberId: String, digits: String) {
        val cents = digits.filter { it.isDigit() }.trimStart('0').take(9).toLongOrNull() ?: 0L
        form.update { it.copy(customSharesCents = it.customSharesCents + (memberId to cents), errorRes = null) }
    }

    fun toggleMember(id: String) {
        form.update { state ->
            val adding = id in state.excludedIds
            val excluded = if (adding) state.excludedIds - id else state.excludedIds + id
            state.copy(
                excludedIds = excluded,
                errorRes = null,
                focusMemberId = if (adding && state.splitMode == SplitMode.Exact) id else null,
            )
        }
    }

    fun onShareFocused() {
        form.update { it.copy(focusMemberId = null) }
    }

    fun openGroupPicker() {
        if (expenseId != null) return
        form.update { it.copy(isPickingGroup = true) }
    }

    private fun loadExpense(id: String) {
        viewModelScope.launch {
            val expense = expenseRepository.findExpense(id) ?: return@launch
            val storedShares = expenseRepository.findActiveShares(id).associate { it.userId to it.amountCents }
            val shares = if (expense.exchangeRate == 1.0) storedShares
            else CurrencyConverter.convertShares(storedShares, 1.0 / expense.exchangeRate, expense.originalAmountCents)
            selectedGroupId.value = expense.groupId
            val memberIds = members.first().map { it.id }
            val isEqual = shares.values.isNotEmpty() && shares.values.max() - shares.values.min() <= 1
            val stored = categoryResolver.stored(expense.category)
            form.update {
                it.copy(
                    category = stored ?: it.category,
                    categoryPicked = stored != null,
                    amountCents = expense.originalAmountCents,
                    currency = expense.originalCurrency,
                    frozenRate = FrozenRate(expense.originalCurrency, expense.exchangeRate),
                    description = expense.description,
                    payerId = expense.paidBy,
                    splitMode = if (isEqual) SplitMode.Equally else SplitMode.Exact,
                    excludedIds = memberIds.filter { memberId -> memberId !in shares }.toSet(),
                    customSharesCents = shares,
                    isPickingGroup = false,
                )
            }
        }
    }

    init {
        viewModelScope.launch {
            receiptHandoff.result.filterNotNull().collect(::applyReceipt)
        }
    }

    private suspend fun applyReceipt(result: ReceiptResult) {
        if (expenseId != null) return
        val currentGroup = groupId.first()
        if (currentGroup != null && currentGroup != result.groupId) return
        selectedGroupId.value = result.groupId
        val memberIds = members.first().map { it.id }
        form.update {
            it.copy(
                amountCents = result.totalCents,
                description = result.description,
                currency = result.currency,
                rateText = null,
                splitMode = SplitMode.ByItem,
                customSharesCents = result.sharesCents,
                excludedIds = memberIds.filter { id -> (result.sharesCents[id] ?: 0L) == 0L }.toSet(),
                isPickingGroup = false,
                errorRes = null,
            )
        }
        receiptHandoff.consume(result)
    }

    fun openCurrencyPicker() {
        form.update { it.copy(isPickingCurrency = true) }
    }

    fun closeCurrencyPicker() {
        form.update { it.copy(isPickingCurrency = false) }
    }

    fun selectCurrency(code: String) {
        form.update { it.copy(currency = code, isPickingCurrency = false, rateText = null, errorRes = null) }
        viewModelScope.launch { ratesRepository.refreshIfStale() }
    }

    fun editRate() {
        val current = uiState.value.rate
        form.update { it.copy(rateText = current?.let(::rateToText) ?: "", errorRes = null) }
    }

    fun onRateChange(text: String) {
        val cleaned = text.filter { it.isDigit() || it == '.' || it == ',' }.take(12)
        form.update { it.copy(rateText = cleaned, errorRes = null) }
    }

    fun useMarketRate() {
        form.update { it.copy(rateText = null, errorRes = null) }
    }

    fun closeGroupPicker() {
        form.update { it.copy(isPickingGroup = false) }
    }

    fun selectGroup(groupId: String) {
        if (groupId != uiState.value.groupId) {
            selectedGroupId.value = groupId
            form.update {
                it.copy(payerId = null, excludedIds = emptySet(), customSharesCents = emptyMap(), currency = null, rateText = null, errorRes = null)
            }
        }
        closeGroupPicker()
    }

    fun save(onSaved: () -> Unit) {
        val state = uiState.value
        if (state.isSaving) return
        val groupId = state.groupId ?: return
        if (state.isConverted && state.rate == null) {
            form.update { it.copy(errorRes = R.string.error_expense_rate) }
            return
        }
        viewModelScope.launch {
            form.update { it.copy(isSaving = true, errorRes = null) }
            expenseService.addExpense(
                groupId = groupId,
                description = state.description,
                amountCents = state.amountCents,
                paidBy = state.payerId,
                sharesCents = state.sharesCents,
                expenseId = expenseId,
                currency = state.currency,
                exchangeRate = if (state.isManualRate) state.rate else null,
                category = state.category.name,
            ).onSuccess {
                form.update { it.copy(isSaving = false) }
                onSaved()
            }.onFailure { error ->
                form.update { it.copy(isSaving = false, errorRes = error.toMessageRes()) }
            }
        }
    }
}

private fun parseRate(text: String): Double? {
    val normalized = text.replace(',', '.')
    if (normalized.count { it == '.' } > 1) return null
    return normalized.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() }
}

private fun rateToText(rate: Double): String =
    BigDecimal.valueOf(rate).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private const val SUGGEST_DEBOUNCE_MS = 300L
