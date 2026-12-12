package com.crunchy.cero.ui.screens.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.ActivityPreferences
import com.crunchy.cero.data.local.dao.ActivityRow
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.repository.ExpenseRepository
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.di.ApplicationScope
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.category.CategoryResolver
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ActivityUiState(
    val sections: List<ActivitySection> = emptyList(),
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean get() = !isLoading && sections.isEmpty()
}

private data class MyActivity(val me: User?, val rows: List<ActivityRow>)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ActivityScreenViewModel @Inject constructor(
    expenseRepository: ExpenseRepository,
    userRepository: UserRepository,
    userService: UserService,
    private val categoryResolver: CategoryResolver,
    private val activityPreferences: ActivityPreferences,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val seenBefore = MutableStateFlow<Long?>(null)

    private val myActivity = userService.currentUser().flatMapLatest { me ->
        if (me == null) flowOf(MyActivity(null, emptyList()))
        else expenseRepository.getActivity(me.id, FEED_LIMIT).map { MyActivity(me, it) }
    }

    val uiState: StateFlow<ActivityUiState> = combine(
        myActivity,
        userRepository.getAll(),
        seenBefore.filterNotNull(),
    ) { activity, users, seen ->
        val myId = activity.me?.id
        val people = users.associate { user ->
            user.id to ActivityPerson(user.id, user.userName, user.userAvatar, isYou = user.id == myId)
        }
        val entries = activity.rows.mapNotNull { row ->
            ActivityFeed.entry(row, people, categoryResolver.stored(row.category))
        }
        val zone = ZoneId.systemDefault()
        ActivityUiState(
            sections = ActivityFeed.sections(entries, seen, LocalDate.now(zone), zone),
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActivityUiState(),
    )

    init {
        viewModelScope.launch {
            seenBefore.value = activityPreferences.lastSeenAt.first()
            activityPreferences.markSeen()
        }
    }

    fun markSeen() {
        appScope.launch { activityPreferences.markSeen() }
    }

    private companion object {
        const val FEED_LIMIT = 200
    }
}
