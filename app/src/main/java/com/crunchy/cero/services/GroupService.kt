package com.crunchy.cero.services

import com.crunchy.cero.data.local.CurrencyPreferences
import com.crunchy.cero.data.local.SessionStore
import com.crunchy.cero.data.local.entity.Group
import com.crunchy.cero.data.local.entity.User
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.exceptions.CannotAddSelfException
import com.crunchy.cero.exceptions.GroupNameBlankException
import com.crunchy.cero.exceptions.NotSignedInException
import com.crunchy.cero.exceptions.UserNotFoundException
import com.crunchy.cero.services.sync.SyncService
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@Singleton
class GroupService @Inject constructor(
    private val userRepository: UserRepository,
    private val groupRepository: GroupRepository,
    private val groupMemberRepository: GroupMemberRepository,
    private val sessionStore: SessionStore,
    private val syncService: SyncService,
    private val currencyPreferences: CurrencyPreferences,
) {

    suspend fun createGroup(
        groupName: String,
        members: List<User> = emptyList(),
        currency: String? = null,
    ): Result<Group> {
        val me = sessionStore.currentUserId.first() ?: return Result.failure(NotSignedInException())
        val name = groupName.trim()
        if (name.isEmpty()) return Result.failure(GroupNameBlankException())
        val group = Group(name = name, currency = currency ?: currencyPreferences.currentHomeCurrency())
        groupRepository.createGroup(group)
        groupMemberRepository.addMember(group.id, me).onFailure { return Result.failure(it) }
        members.forEach { member ->
            groupMemberRepository.addMember(group.id, member.id).onFailure { return Result.failure(it) }
        }
        syncService.requestPush()
        return Result.success(group)
    }

    suspend fun searchUser(userName: String): Result<User> {
        val me = sessionStore.currentUserId.first() ?: return Result.failure(NotSignedInException())
        return try {
            val user = userRepository.findByUserName(userName.trim())
            when {
                user == null -> Result.failure(UserNotFoundException(userName))
                user.id == me -> Result.failure(CannotAddSelfException())
                else -> Result.success(user)
            }
        } catch (e: RestException) {
            Result.failure(e)
        } catch (e: HttpRequestException) {
            Result.failure(e)
        } catch (e: HttpRequestTimeoutException) {
            Result.failure(e)
        }
    }

    suspend fun addMember(groupId: String, user: User): Result<Unit> {
        userRepository.saveFromServer(user)
        return groupMemberRepository.addMember(groupId, user.id)
            .onSuccess { syncService.requestPush() }
    }

    suspend fun addFriend(user: User): Result<Group> {
        val me = sessionStore.currentUserId.first() ?: return Result.failure(NotSignedInException())
        if (user.id == me) return Result.failure(CannotAddSelfException())

        userRepository.saveFromServer(user)
        val group = Group(
            id = directGroupId(me, user.id),
            name = "direct",
            isDirect = true,
            currency = currencyPreferences.currentHomeCurrency(),
        )
        groupRepository.createGroup(group)
        groupMemberRepository.addMember(group.id, me).onFailure { return Result.failure(it) }
        return groupMemberRepository.addMember(group.id, user.id)
            .onSuccess { syncService.requestPush() }
            .map { group }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun friends(): Flow<List<User>> = sessionStore.currentUserId.flatMapLatest { me ->
        if (me == null) flowOf(emptyList()) else groupMemberRepository.getFriends(me)
    }

    fun directGroupId(a: String, b: String): String {
        val key = "direct:" + listOf(a, b).sorted().joinToString(":")
        return UUID.nameUUIDFromBytes(key.toByteArray()).toString()
    }
}
