package com.crunchy.cero.ui.screens.creategroup

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.CurrencyPreferences
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.exceptions.toMessageRes
import com.crunchy.cero.services.GroupService
import com.crunchy.cero.services.UserService
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendOption(
    val id: String,
    val name: String,
    val username: String,
    val avatar: UserAvatar,
)

data class CreateGroupUiState(
    val groupName: String,
    val myAvatar: UserAvatar,
    val friends: List<FriendOption>,
    val selectedIds: Set<String>,
    @StringRes val errorRes: Int? = null,
    val currency: String = DEFAULT_CURRENCY,
    val isPickingCurrency: Boolean = false,
) {
    val selected: List<FriendOption> get() = friends.filter { it.id in selectedIds }
    val memberCount: Int get() = selectedIds.size + 1
}

val SampleCreateGroupUiState = CreateGroupUiState(
    groupName = "Lisbon trip",
    myAvatar = UserAvatar(AvatarAnimal.Fox),
    friends = listOf(
        FriendOption("ama", "Ama", "ama.o", UserAvatar(AvatarAnimal.Cat)),
        FriendOption("yaw", "Yaw", "yaw", UserAvatar(AvatarAnimal.Bear)),
        FriendOption("kofi", "Kofi", "kofi.m", UserAvatar(AvatarAnimal.Owl)),
        FriendOption("lena", "Lena", "lena.k", UserAvatar(AvatarAnimal.Frog)),
    ),
    selectedIds = setOf("ama", "yaw"),
)

@HiltViewModel
class CreateGroupScreenViewModel @Inject constructor(
    private val groupService: GroupService,
    userService: UserService,
    currencyPreferences: CurrencyPreferences,
) : ViewModel() {

    private val groupName = MutableStateFlow("")
    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val errorRes = MutableStateFlow<Int?>(null)
    private val chosenCurrency = MutableStateFlow<String?>(null)
    private val isPickingCurrency = MutableStateFlow(false)

    private val currency: StateFlow<String> =
        combine(chosenCurrency, currencyPreferences.homeCurrency) { chosen, home -> chosen ?: home }
            .stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_CURRENCY)

    private val form = combine(groupName, errorRes, currency, isPickingCurrency) { name, error, code, picking ->
        CreateGroupForm(name, error, code, picking)
    }

    private val friends: StateFlow<List<User>> = groupService.friends()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val uiState: StateFlow<CreateGroupUiState> = combine(
        form,
        selectedIds,
        friends,
        userService.currentUser(),
    ) { form, selected, friends, me ->
        CreateGroupUiState(
            groupName = form.name,
            myAvatar = me?.userAvatar ?: UserAvatar(AvatarAnimal.Fox),
            friends = friends.map { it.toOption() },
            selectedIds = selected,
            errorRes = form.errorRes,
            currency = form.currency,
            isPickingCurrency = form.isPickingCurrency,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CreateGroupUiState(groupName = "", myAvatar = UserAvatar(AvatarAnimal.Fox), friends = emptyList(), selectedIds = emptySet()),
    )

    fun onGroupNameChange(name: String) {
        groupName.value = name
        errorRes.value = null
    }

    fun openCurrencyPicker() {
        isPickingCurrency.value = true
    }

    fun closeCurrencyPicker() {
        isPickingCurrency.value = false
    }

    fun selectCurrency(code: String) {
        chosenCurrency.value = code
        isPickingCurrency.value = false
    }

    fun toggleFriend(id: String) {
        selectedIds.update { if (id in it) it - id else it + id }
    }

    fun createGroup(onCreated: () -> Unit) {
        val members = friends.value.filter { it.id in selectedIds.value }
        viewModelScope.launch {
            groupService.createGroup(groupName.value, members, currency.value).fold(
                onSuccess = { onCreated() },
                onFailure = { errorRes.value = it.toMessageRes() },
            )
        }
    }

    private fun User.toOption() = FriendOption(
        id = id,
        name = userName,
        username = userName,
        avatar = userAvatar,
    )
}

private data class CreateGroupForm(
    val name: String,
    @StringRes val errorRes: Int?,
    val currency: String,
    val isPickingCurrency: Boolean,
)
