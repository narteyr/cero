package com.crunchy.cero.ui.screens.addfriend

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.exceptions.UserNotFoundException
import com.crunchy.cero.services.GroupService
import com.crunchy.cero.services.UserService
import com.crunchy.cero.exceptions.toMessageRes
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserMatch(
    val id: String,
    val name: String,
    val username: String,
    val avatar: UserAvatar,
    val isFriend: Boolean,
)

data class AddFriendUiState(
    val query: String,
    val matches: List<UserMatch>,
    val myUsername: String,
    val myAvatar: UserAvatar,
    @StringRes val errorRes: Int? = null,
    val isSearching: Boolean = false,
    val noMatchFor: String? = null,
)

private val SampleUsers = listOf(
    UserMatch("kofi.m", "Kofi Mensah", "kofi.m", UserAvatar(AvatarAnimal.Owl), isFriend = true),
    UserMatch("kofi_a", "Kofi Asante", "kofi_a", UserAvatar(AvatarAnimal.Rabbit), isFriend = false),
    UserMatch("kofiya", "Kofiya B.", "kofiya", UserAvatar(AvatarAnimal.Frog), isFriend = false),
)

val SampleAddFriendUiState = AddFriendUiState(
    query = "@kofi",
    matches = SampleUsers,
    myUsername = "richmond",
    myAvatar = UserAvatar(AvatarAnimal.Fox),
)

@OptIn(FlowPreview::class)
@HiltViewModel
class AddFriendScreenViewModel @Inject constructor(
    private val groupService: GroupService,
    userService: UserService,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val foundUser = MutableStateFlow<User?>(null)
    private val errorRes = MutableStateFlow<Int?>(null)
    private val settledTerm = MutableStateFlow("")

    private val search = combine(query, settledTerm) { query, settled ->
        val term = query.normalized()
        SearchProgress(query, term.length >= MIN_SEARCH_LENGTH && term != settled, settled)
    }

    val uiState: StateFlow<AddFriendUiState> = combine(
        search,
        foundUser,
        groupService.friends(),
        userService.currentUser(),
        errorRes,
    ) { (query, searching, settled), found, friends, me, error ->
        AddFriendUiState(
            query = query,
            isSearching = searching,
            noMatchFor = settled.takeIf { found == null && error == null && it.length >= MIN_SEARCH_LENGTH },
            matches = listOfNotNull(found?.toMatch(isFriend = friends.any { it.id == found.id })),
            myUsername = me?.userName.orEmpty(),
            myAvatar = me?.userAvatar ?: UserAvatar(AvatarAnimal.Fox),
            errorRes = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AddFriendUiState(query = "", matches = emptyList(), myUsername = "", myAvatar = UserAvatar(AvatarAnimal.Fox)),
    )

    init {
        viewModelScope.launch {
            query
                .map { it.normalized() }
                .debounce(400)
                .distinctUntilChanged()
                .collectLatest { term -> search(term) }
        }
    }

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun addFriend(id: String) {
        val user = foundUser.value?.takeIf { it.id == id } ?: return
        viewModelScope.launch {
            groupService.addFriend(user).onFailure { errorRes.value = it.toMessageRes() }
        }
    }

    private suspend fun search(term: String) {
        errorRes.value = null
        if (term.length < MIN_SEARCH_LENGTH) {
            foundUser.value = null
            settledTerm.value = term
            return
        }
        groupService.searchUser(term).fold(
            onSuccess = { foundUser.value = it },
            onFailure = {
                foundUser.value = null
                if (it !is UserNotFoundException) errorRes.value = it.toMessageRes()
            },
        )
        settledTerm.value = term
    }

    private fun String.normalized() = removePrefix("@").trim()

    private data class SearchProgress(val query: String, val searching: Boolean, val settled: String)

    private fun User.toMatch(isFriend: Boolean) = UserMatch(
        id = id,
        name = userName,
        username = userName,
        avatar = userAvatar,
        isFriend = isFriend,
    )

    private companion object {
        const val MIN_SEARCH_LENGTH = 3
    }
}
