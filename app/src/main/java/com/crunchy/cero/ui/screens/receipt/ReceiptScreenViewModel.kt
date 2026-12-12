package com.crunchy.cero.ui.screens.receipt

import androidx.lifecycle.ViewModel
import com.crunchy.cero.ui.components.AvatarAnimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class ReceiptPerson(
    val id: String,
    val name: String,
    val username: String,
    val avatar: AvatarAnimal,
    val isYou: Boolean = false,
)

data class ReceiptItem(
    val id: String,
    val name: String,
    val priceCents: Long,
    val eaterIds: Set<String>,
)

enum class AssignMode { ByItem, ByPerson }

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
) {
    val itemsCents: Long get() = items.sumOf { it.priceCents }

    val differenceCents: Long get() = totalCents - itemsCents - serviceCents

    val addsUp: Boolean get() = differenceCents == 0L

    val isLargeGroup: Boolean get() = people.size > INLINE_PEOPLE_LIMIT

    val activePerson: ReceiptPerson? get() = people.firstOrNull { it.id == activePersonId } ?: people.firstOrNull()

    val pickerItem: ReceiptItem? get() = items.firstOrNull { it.id == pickerItemId }

    fun shareCents(personId: String): Long = items
        .filter { personId in it.eaterIds && it.eaterIds.isNotEmpty() }
        .sumOf { it.priceCents / it.eaterIds.size }

    companion object {
        const val INLINE_PEOPLE_LIMIT = 5
    }
}

private val SmallGroup = listOf(
    ReceiptPerson("me", "Richmond", "richmond", AvatarAnimal.Fox, isYou = true),
    ReceiptPerson("ama", "Ama", "ama.o", AvatarAnimal.Cat),
    ReceiptPerson("yaw", "Yaw", "yaw", AvatarAnimal.Bear),
)

private val LargeGroup = SmallGroup + listOf(
    ReceiptPerson("kofi", "Kofi", "kofi.m", AvatarAnimal.Owl),
    ReceiptPerson("lena", "Lena", "lena.k", AvatarAnimal.Frog),
    ReceiptPerson("esi", "Esi", "esi.b", AvatarAnimal.Rabbit),
    ReceiptPerson("kwame", "Kwame", "kwame_a", AvatarAnimal.Bear),
    ReceiptPerson("abena", "Abena", "abena", AvatarAnimal.Cat),
    ReceiptPerson("nana", "Nana", "nana.y", AvatarAnimal.Owl),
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

@HiltViewModel
class ReceiptScreenViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SampleLargeReceiptUiState)
    val uiState: StateFlow<ReceiptUiState> = _uiState.asStateFlow()

    fun toggleEater(itemId: String, personId: String) {
        updateItem(itemId) { eaters -> if (personId in eaters) eaters - personId else eaters + personId }
    }

    fun selectEveryone(itemId: String) {
        val all = _uiState.value.people.map { it.id }.toSet()
        updateItem(itemId) { all }
    }

    fun clearEaters(itemId: String) {
        updateItem(itemId) { emptySet() }
    }

    fun setMode(mode: AssignMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun selectPerson(personId: String) {
        _uiState.update { it.copy(activePersonId = personId) }
    }

    fun openPicker(itemId: String) {
        _uiState.update { it.copy(pickerItemId = itemId) }
    }

    fun closePicker() {
        _uiState.update { it.copy(pickerItemId = null) }
    }

    private fun updateItem(itemId: String, change: (Set<String>) -> Set<String>) {
        _uiState.update { state ->
            state.copy(items = state.items.map { if (it.id == itemId) it.copy(eaterIds = change(it.eaterIds)) else it })
        }
    }
}
