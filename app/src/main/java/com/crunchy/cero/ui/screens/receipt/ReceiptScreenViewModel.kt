package com.crunchy.cero.ui.screens.receipt

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.ai.ReceiptReader
import com.crunchy.cero.ai.ScannedItem
import com.crunchy.cero.ai.ScannedReceipt
import com.crunchy.cero.ai.TrainingScanStore
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.money.Allocator
import com.crunchy.cero.data.repository.GroupMemberRepository
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.camera.CameraService
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReceiptPerson(
    val id: String,
    val name: String,
    val username: String,
    val avatar: UserAvatar,
    val isYou: Boolean = false,
)

data class ReceiptItem(
    val id: String,
    val name: String,
    val priceCents: Long,
    val eaterIds: Set<String>,
)

enum class AssignMode { ByItem, ByPerson }

enum class ReceiptPhase { Capturing, Reading, Review, Failed }

sealed interface ReceiptEdit {
    data class Item(val id: String?) : ReceiptEdit
    data object Extras : ReceiptEdit
    data object Total : ReceiptEdit
}

data class ReceiptUiState(
    val merchant: String,
    val groupName: String,
    val people: List<ReceiptPerson>,
    val items: List<ReceiptItem>,
    val serviceCents: Long,
    val totalCents: Long,
    val mode: AssignMode = AssignMode.ByItem,
    val activePersonId: String? = null,
    val pickerItemId: String? = null,
    val phase: ReceiptPhase = ReceiptPhase.Review,
    val captureRequest: Int = 0,
    val currency: String = DEFAULT_CURRENCY,
    val isPickingCurrency: Boolean = false,
    val edit: ReceiptEdit? = null,
    val canSaveScan: Boolean = false,
    val scanSaved: Boolean = false,
) {
    val itemsCents: Long get() = items.sumOf { it.priceCents }

    val everyItemAssigned: Boolean get() = items.all { it.eaterIds.isNotEmpty() }

    val canSend: Boolean
        get() = phase == ReceiptPhase.Review && items.isNotEmpty() && totalCents > 0 && addsUp && everyItemAssigned

    val itemShares: Map<String, Long>
        get() = items
            .filter { it.eaterIds.isNotEmpty() }
            .fold(emptyMap()) { acc, item ->
                Allocator.merge(acc, Allocator.byWeight(item.priceCents, item.eaterIds.associateWith { 1L }))
            }

    val finalShares: Map<String, Long>
        get() {
            val base = itemShares
            if (base.isEmpty()) return emptyMap()
            return Allocator.merge(base, Allocator.byWeight(totalCents - itemsCents, base))
        }

    val differenceCents: Long get() = totalCents - itemsCents - serviceCents

    val addsUp: Boolean get() = differenceCents == 0L

    val isLargeGroup: Boolean get() = people.size > INLINE_PEOPLE_LIMIT

    val activePerson: ReceiptPerson? get() = people.firstOrNull { it.id == activePersonId } ?: people.firstOrNull()

    val pickerItem: ReceiptItem? get() = items.firstOrNull { it.id == pickerItemId }

    fun shareCents(personId: String): Long = itemShares[personId] ?: 0L

    companion object {
        const val INLINE_PEOPLE_LIMIT = 5
    }
}

private val SmallGroup = listOf(
    ReceiptPerson("me", "Richmond", "richmond", UserAvatar(AvatarAnimal.Fox), isYou = true),
    ReceiptPerson("ama", "Ama", "ama.o", UserAvatar(AvatarAnimal.Cat)),
    ReceiptPerson("yaw", "Yaw", "yaw", UserAvatar(AvatarAnimal.Bear)),
)

private val LargeGroup = SmallGroup + listOf(
    ReceiptPerson("kofi", "Kofi", "kofi.m", UserAvatar(AvatarAnimal.Owl)),
    ReceiptPerson("lena", "Lena", "lena.k", UserAvatar(AvatarAnimal.Frog)),
    ReceiptPerson("esi", "Esi", "esi.b", UserAvatar(AvatarAnimal.Rabbit)),
    ReceiptPerson("kwame", "Kwame", "kwame_a", UserAvatar(AvatarAnimal.Bear)),
    ReceiptPerson("abena", "Abena", "abena", UserAvatar(AvatarAnimal.Cat)),
    ReceiptPerson("nana", "Nana", "nana.y", UserAvatar(AvatarAnimal.Owl)),
)

val SampleReceiptUiState = ReceiptUiState(
    merchant = "Ramiro",
    groupName = "Lisbon trip",
    people = SmallGroup,
    items = listOf(
        ReceiptItem("prawns", "Garlic prawns", 3_800, setOf("me", "ama", "yaw")),
        ReceiptItem("clams", "Clams bulhão pato", 2_400, setOf("me", "ama")),
        ReceiptItem("steak", "Steak sandwich", 2_200, setOf("yaw")),
        ReceiptItem("wine", "Vinho verde", 3_600, setOf("me", "ama", "yaw")),
        ReceiptItem("bread", "Bread and olives", 900, setOf("me", "ama", "yaw")),
    ),
    serviceCents = 1_500,
    totalCents = 14_400,
)

private val everyone = LargeGroup.map { it.id }.toSet()

val SampleLargeReceiptUiState = ReceiptUiState(
    merchant = "Ramiro",
    groupName = "Office lunch",
    people = LargeGroup,
    items = listOf(
        ReceiptItem("prawns", "Garlic prawns", 7_600, everyone),
        ReceiptItem("clams", "Clams bulhão pato", 4_800, setOf("me", "ama", "kofi", "lena")),
        ReceiptItem("steak", "Steak sandwich", 2_200, setOf("yaw")),
        ReceiptItem("octopus", "Grilled octopus", 2_600, setOf("esi", "kwame")),
        ReceiptItem("wine", "Vinho verde, 3 bottles", 10_800, everyone - "abena"),
        ReceiptItem("water", "Sparkling water", 600, setOf("abena")),
        ReceiptItem("bread", "Bread and olives", 1_800, everyone),
    ),
    serviceCents = 3_000,
    totalCents = 33_400,
)

private data class ReceiptDraft(
    val merchant: String = "",
    val items: List<ReceiptItem> = emptyList(),
    val serviceCents: Long = 0,
    val totalCents: Long = 0,
    val currency: String? = null,
    val mode: AssignMode = AssignMode.ByItem,
    val activePersonId: String? = null,
    val pickerItemId: String? = null,
    val phase: ReceiptPhase = ReceiptPhase.Capturing,
    val captureRequest: Int = 1,
    val isPickingCurrency: Boolean = false,
    val edit: ReceiptEdit? = null,
    val scanSaved: Boolean = false,
)

@HiltViewModel(assistedFactory = ReceiptScreenViewModel.Factory::class)
class ReceiptScreenViewModel @AssistedInject constructor(
    @Assisted private val groupId: String,
    groupRepository: GroupRepository,
    private val groupMemberRepository: GroupMemberRepository,
    userService: UserService,
    private val receiptReader: ReceiptReader,
    private val cameraService: CameraService,
    private val receiptHandoff: ReceiptHandoff,
    private val trainingScans: TrainingScanStore,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(groupId: String): ReceiptScreenViewModel
    }

    private val draft = MutableStateFlow(ReceiptDraft())

    private val people: StateFlow<List<ReceiptPerson>> = combine(
        groupMemberRepository.getGroupMembers(groupId),
        userService.currentUser(),
    ) { users, me ->
        users.sortedByDescending { it.id == me?.id }.map { user ->
            ReceiptPerson(
                id = user.id,
                name = user.userName,
                username = user.userName,
                avatar = user.userAvatar,
                isYou = user.id == me?.id,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val uiState: StateFlow<ReceiptUiState> = combine(
        draft,
        groupRepository.getById(groupId),
        people,
    ) { draft, group, people ->
        ReceiptUiState(
            merchant = draft.merchant,
            groupName = if (group?.isDirect == true) people.firstOrNull { !it.isYou }?.name.orEmpty() else group?.name.orEmpty(),
            people = people,
            items = draft.items,
            serviceCents = draft.serviceCents,
            totalCents = draft.totalCents,
            mode = draft.mode,
            activePersonId = draft.activePersonId,
            pickerItemId = draft.pickerItemId,
            phase = draft.phase,
            captureRequest = draft.captureRequest,
            currency = draft.currency ?: group?.currency ?: DEFAULT_CURRENCY,
            isPickingCurrency = draft.isPickingCurrency,
            edit = draft.edit,
            canSaveScan = trainingScans.isEnabled,
            scanSaved = draft.scanSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReceiptUiState(
            merchant = "",
            groupName = "",
            people = emptyList(),
            items = emptyList(),
            serviceCents = 0,
            totalCents = 0,
            phase = ReceiptPhase.Capturing,
        ),
    )

    fun newPhotoUri(): Uri = cameraService.newPhotoUri()

    fun onImage(uri: Uri) {
        draft.update { it.copy(phase = ReceiptPhase.Reading, scanSaved = false) }
        viewModelScope.launch {
            val result = receiptReader.read(uri)
            cameraService.discard(uri)
            cameraService.clear()
            result.onSuccess { receipt ->
                val everyone = people.value.map { it.id }.toSet()
                draft.update {
                    it.copy(
                        merchant = receipt.merchant.orEmpty(),
                        items = receipt.items.map { item ->
                            ReceiptItem(
                                id = UUID.randomUUID().toString(),
                                name = item.name,
                                priceCents = item.amountCents,
                                eaterIds = everyone,
                            )
                        },
                        serviceCents = receipt.extrasCents,
                        totalCents = receipt.totalCents,
                        currency = receipt.currency ?: it.currency,
                        phase = ReceiptPhase.Review,
                        pickerItemId = null,
                    )
                }
            }.onFailure {
                draft.update { it.copy(phase = ReceiptPhase.Failed) }
            }
        }
    }

    fun onCaptureCancelled(): Boolean {
        val current = draft.value
        if (current.items.isEmpty() && current.phase != ReceiptPhase.Failed) return true
        draft.update { it.copy(phase = if (it.items.isEmpty()) ReceiptPhase.Failed else ReceiptPhase.Review) }
        return false
    }

    fun scanAgain() {
        draft.update { it.copy(phase = ReceiptPhase.Capturing, captureRequest = it.captureRequest + 1) }
    }

    fun typeItemsIn() {
        draft.update { it.copy(phase = ReceiptPhase.Review) }
    }

    fun openCurrencyPicker() {
        draft.update { it.copy(isPickingCurrency = true) }
    }

    fun closeCurrencyPicker() {
        draft.update { it.copy(isPickingCurrency = false) }
    }

    fun selectCurrency(code: String) {
        draft.update { it.copy(currency = code, isPickingCurrency = false) }
    }

    fun toggleEater(itemId: String, personId: String) {
        updateItem(itemId) { eaters -> if (personId in eaters) eaters - personId else eaters + personId }
    }

    fun selectEveryone(itemId: String) {
        val all = people.value.map { it.id }.toSet()
        updateItem(itemId) { all }
    }

    fun clearEaters(itemId: String) {
        updateItem(itemId) { emptySet() }
    }

    fun setMode(mode: AssignMode) {
        draft.update { it.copy(mode = mode) }
    }

    fun selectPerson(personId: String) {
        draft.update { it.copy(activePersonId = personId) }
    }

    fun openPicker(itemId: String) {
        draft.update { it.copy(pickerItemId = itemId) }
    }

    fun closePicker() {
        draft.update { it.copy(pickerItemId = null) }
    }

    fun editItem(id: String) {
        draft.update { it.copy(edit = ReceiptEdit.Item(id)) }
    }

    fun newItem() {
        draft.update { it.copy(edit = ReceiptEdit.Item(null)) }
    }

    fun editExtras() {
        draft.update { it.copy(edit = ReceiptEdit.Extras) }
    }

    fun editTotal() {
        draft.update { it.copy(edit = ReceiptEdit.Total) }
    }

    fun dismissEdit() {
        draft.update { it.copy(edit = null) }
    }

    fun saveEdit(name: String, cents: Long) {
        val everyone = people.value.map { it.id }.toSet()
        draft.update { state ->
            when (val edit = state.edit) {
                is ReceiptEdit.Item -> {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty() || cents <= 0) return@update state
                    val items = if (edit.id == null) {
                        state.items + ReceiptItem(UUID.randomUUID().toString(), cleanName, cents, everyone)
                    } else {
                        state.items.map { if (it.id == edit.id) it.copy(name = cleanName, priceCents = cents) else it }
                    }
                    state.copy(items = items, edit = null)
                }
                ReceiptEdit.Extras -> state.copy(serviceCents = cents, edit = null)
                ReceiptEdit.Total -> state.copy(totalCents = cents, edit = null)
                null -> state
            }
        }
    }

    fun deleteItem(id: String) {
        draft.update { state ->
            state.copy(
                items = state.items.filterNot { it.id == id },
                edit = null,
                pickerItemId = state.pickerItemId?.takeIf { it != id },
            )
        }
    }

    fun sendSplit(fallbackDescription: String): Boolean {
        val state = uiState.value
        if (!state.canSend) return false
        receiptHandoff.send(
            ReceiptResult(
                groupId = groupId,
                description = state.merchant.ifBlank { fallbackDescription },
                currency = state.currency,
                totalCents = state.totalCents,
                sharesCents = state.finalShares,
            )
        )
        return true
    }

    fun saveScanForTraining() {
        val state = uiState.value
        val corrected = ScannedReceipt(
            merchant = state.merchant.ifBlank { null },
            items = state.items.map { ScannedItem(it.name, it.priceCents) },
            subtotalCents = null,
            extrasCents = state.serviceCents,
            totalCents = state.totalCents,
            currency = state.currency,
        )
        viewModelScope.launch {
            val saved = trainingScans.save(corrected) != null
            draft.update { it.copy(scanSaved = saved) }
        }
    }

    override fun onCleared() {
        trainingScans.discard()
        cameraService.clear()
    }

    private fun updateItem(itemId: String, change: (Set<String>) -> Set<String>) {
        draft.update { state ->
            state.copy(items = state.items.map { if (it.id == itemId) it.copy(eaterIds = change(it.eaterIds)) else it })
        }
    }
}
