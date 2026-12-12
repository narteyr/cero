package com.crunchy.cero.ui.screens.home

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.CurrencyPreferences
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.money.CurrencyConverter
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.RatesRepository
import com.crunchy.cero.exceptions.toMessageRes
import com.crunchy.cero.services.BalanceService
import com.crunchy.cero.services.GroupService
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.sync.SyncService
import com.crunchy.cero.services.sync.SyncStatus
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BalanceDirection { OwesYou, YouOwe, Settled }

data class OpenBalance(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountCents: Long,
    val direction: BalanceDirection,
    val isGroup: Boolean,
    val memberNames: List<String> = emptyList(),
    val groupId: String = id,
    val currency: String = DEFAULT_CURRENCY,
    val homeCents: Long? = amountCents,
    val avatar: UserAvatar? = null,
)

data class HomeUiState(
    val username: String,
    val avatar: UserAvatar,
    val balances: List<OpenBalance>,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    @StringRes val syncErrorRes: Int? = null,
    val homeCurrency: String = DEFAULT_CURRENCY,
    val isLoaded: Boolean = true,
) {
    private val open: List<OpenBalance> get() = balances.filter { it.direction != BalanceDirection.Settled }

    val netCents: Long
        get() = open.sumOf {
            when (it.direction) {
                BalanceDirection.OwesYou -> it.homeCents ?: 0L
                BalanceDirection.YouOwe -> -(it.homeCents ?: 0L)
                BalanceDirection.Settled -> 0L
            }
        }

    val isConverted: Boolean get() = open.any { it.currency != homeCurrency && it.homeCents != null }

    val hasMissingRates: Boolean get() = open.any { it.homeCents == null }
}

private data class HomeMoney(
    val netByGroup: Map<String, Long>,
    val currencyById: Map<String, String>,
    val homeCurrency: String,
    val ratesPerEur: Map<String, Double>,
) {
    fun currencyOf(groupId: String): String = currencyById[groupId] ?: homeCurrency

    fun toHome(cents: Long, currency: String): Long? =
        CurrencyConverter.rate(currency, homeCurrency, ratesPerEur)?.let { CurrencyConverter.convert(cents, it) }
}

val SampleHomeUiState = HomeUiState(
    username = "richmond",
    avatar = UserAvatar(AvatarAnimal.Fox),
    balances = listOf(
        OpenBalance("lisbon", "Lisbon trip", "", 9_600, BalanceDirection.OwesYou, isGroup = true, memberNames = listOf("Ama", "Yaw")),
        OpenBalance("kofi", "Kofi", "@kofi.m", 3_000, BalanceDirection.OwesYou, isGroup = false),
        OpenBalance("flat4b", "Flat 4B", "", 4_150, BalanceDirection.YouOwe, isGroup = true, memberNames = listOf("Lena")),
    ),
)

@HiltViewModel
class HomeScreenViewModel @Inject constructor(
    userService: UserService,
    groupService: GroupService,
    groupRepository: GroupRepository,
    groupMemberRepository: GroupMemberRepository,
    balanceService: BalanceService,
    currencyPreferences: CurrencyPreferences,
    private val ratesRepository: RatesRepository,
    private val syncService: SyncService,
) : ViewModel() {

    init {
        viewModelScope.launch { ratesRepository.refreshIfStale() }
    }

    private data class RefreshState(
        val isRefreshing: Boolean = false,
        val isOffline: Boolean = false,
        val isSyncing: Boolean = false,
        val syncSettled: Boolean = false,
        @StringRes val errorRes: Int? = null,
    )

    private val refreshState = MutableStateFlow(RefreshState())

    private val money = combine(
        balanceService.myNetByGroup(),
        groupRepository.currencyById(),
        currencyPreferences.homeCurrency,
        ratesRepository.observeRates(),
        ::HomeMoney,
    )

    private val friendsWithMoney = combine(groupService.friends(), money, ::Pair)

    private val firstSyncGrace = flow {
        emit(false)
        delay(FIRST_SYNC_GRACE_MILLIS)
        emit(true)
    }

    private val syncState = combine(refreshState, syncService.status, firstSyncGrace) { refresh, status, graceOver ->
        refresh.copy(
            isSyncing = status == SyncStatus.Syncing,
            isOffline = status == SyncStatus.Offline,
            syncSettled = graceOver || syncService.lastSyncedAt > 0L ||
                status is SyncStatus.Synced || status is SyncStatus.Offline || status is SyncStatus.Failed,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        userService.currentUser(),
        groupRepository.getAll(),
        groupMemberRepository.getAllMemberNames(),
        friendsWithMoney,
        syncState,
    ) { me, groups, memberNames, (friends, money), refresh ->
        val netByGroup = money.netByGroup
        val myId = me?.id
        val membersByGroup = memberNames.groupBy { it.groupId }
        val myGroups = groups.filter { group -> membersByGroup[group.id].orEmpty().any { it.userId == myId } }

        val groupRows = myGroups.map { group ->
            val net = netByGroup[group.id] ?: 0L
            val currency = money.currencyOf(group.id)
            OpenBalance(
                currency = currency,
                homeCents = money.toHome(abs(net), currency),
                id = group.id,
                title = group.name,
                subtitle = "",
                amountCents = abs(net),
                direction = net.toDirection(),
                isGroup = true,
                memberNames = membersByGroup[group.id].orEmpty()
                    .filter { it.userId != myId }
                    .map { it.userName },
            )
        }
        val friendRows = friends.map { friend ->
            val directId = if (myId == null) "" else groupService.directGroupId(myId, friend.id)
            val net = netByGroup[directId] ?: 0L
            val currency = money.currencyOf(directId)
            OpenBalance(
                currency = currency,
                homeCents = money.toHome(abs(net), currency),
                id = friend.id,
                groupId = directId,
                title = friend.userName,
                subtitle = "@${friend.userName}",
                amountCents = abs(net),
                direction = net.toDirection(),
                isGroup = false,
                avatar = friend.userAvatar,
            )
        }

        val balances = groupRows + friendRows
        val loaded = balances.isNotEmpty() || refresh.syncSettled
        HomeUiState(
            username = me?.userName.orEmpty(),
            avatar = me?.userAvatar ?: UserAvatar(AvatarAnimal.Fox),
            balances = balances,
            isLoaded = loaded,
            isRefreshing = refresh.isRefreshing || refresh.isSyncing && balances.isEmpty() && loaded,
            isOffline = refresh.isOffline,
            syncErrorRes = refresh.errorRes,
            homeCurrency = money.homeCurrency,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(username = "", avatar = UserAvatar(AvatarAnimal.Fox), balances = emptyList(), isLoaded = false),
    )

    fun refresh() {
        if (refreshState.value.isRefreshing) return
        viewModelScope.launch {
            refreshState.value = refreshState.value.copy(isRefreshing = true)
            ratesRepository.refreshIfStale()
            val error = syncService.sync().exceptionOrNull()
            refreshState.value = when (error) {
                null -> RefreshState()
                is HttpRequestException, is HttpRequestTimeoutException -> RefreshState()
                else -> RefreshState(errorRes = error.toMessageRes())
            }
        }
    }

    private fun Long.toDirection(): BalanceDirection = when {
        this > 0 -> BalanceDirection.OwesYou
        this < 0 -> BalanceDirection.YouOwe
        else -> BalanceDirection.Settled
    }
}

private const val FIRST_SYNC_GRACE_MILLIS = 10_000L
