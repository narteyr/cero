package com.crunchy.cero.services.activity

import com.crunchy.cero.data.local.ActivityPreferences
import com.crunchy.cero.data.repository.ExpenseRepository
import com.crunchy.cero.services.UserService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ActivityBadge @Inject constructor(
    userService: UserService,
    expenseRepository: ExpenseRepository,
    activityPreferences: ActivityPreferences,
) {
    private val latestFromOthers: Flow<Long?> = userService.currentUser().flatMapLatest { me ->
        if (me == null) flowOf(null) else expenseRepository.getLatestActivityFromOthers(me.id)
    }

    val hasNew: Flow<Boolean> = combine(latestFromOthers, activityPreferences.lastSeenAt) { latest, seen ->
        latest != null && latest > seen
    }.distinctUntilChanged()
}
