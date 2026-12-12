package com.crunchy.cero.ui.screens.pay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.services.UserService
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.avatarAnimal
import com.crunchy.cero.ui.screens.paymentmethods.PaymentMethod
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

const val CASH_METHOD_ID = "cash"

val PaymentMethod.isCash: Boolean get() = id == CASH_METHOD_ID

data class PayUiState(
    val payerAvatar: AvatarAnimal,
    val payeeName: String,
    val payeeAvatar: AvatarAnimal,
    val groupName: String,
    val amountCents: Long,
    val methods: List<PaymentMethod>,
    val selectedMethodId: String,
    val isConfirmed: Boolean,
    val isDirectGroup: Boolean = false,
    val currency: String = DEFAULT_CURRENCY,
) {
    val selectedMethod: PaymentMethod get() = methods.first { it.id == selectedMethodId }
}

val SamplePayMethods = listOf(
    PaymentMethod("revolut", "Revolut", "R", "@lena.k"),
    PaymentMethod("paypal", "PayPal", "P", "lena.k"),
    PaymentMethod(CASH_METHOD_ID, "Cash", "$", null),
)

val SamplePayUiState = PayUiState(
    payerAvatar = AvatarAnimal.Fox,
    payeeName = "Lena",
    payeeAvatar = AvatarAnimal.Frog,
    groupName = "Flat 4B",
    amountCents = 4150,
    methods = SamplePayMethods,
    selectedMethodId = "revolut",
    isConfirmed = false,
)

@HiltViewModel(assistedFactory = PayScreenViewModel.Factory::class)
class PayScreenViewModel @AssistedInject constructor(
    @Assisted("groupId") groupId: String,
    @Assisted("payeeId") payeeId: String,
    @Assisted amountCents: Long,
    userService: UserService,
    userRepository: UserRepository,
    groupRepository: GroupRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("groupId") groupId: String,
            @Assisted("payeeId") payeeId: String,
            amountCents: Long,
        ): PayScreenViewModel
    }

    private val selection = MutableStateFlow(Selection(methodId = SamplePayMethods.first().id))

    private data class Selection(val methodId: String, val isConfirmed: Boolean = false)

    val uiState: StateFlow<PayUiState> = combine(
        userService.currentUser(),
        userRepository.getById(payeeId),
        groupRepository.getById(groupId),
        selection,
    ) { me, payee, group, selection ->
        PayUiState(
            payerAvatar = me?.avatarAnimal ?: AvatarAnimal.Fox,
            payeeName = payee?.userName.orEmpty(),
            payeeAvatar = payee?.avatarAnimal ?: AvatarAnimal.forKey(payeeId),
            groupName = group?.name.orEmpty(),
            amountCents = amountCents,
            methods = SamplePayMethods,
            selectedMethodId = selection.methodId,
            isConfirmed = selection.isConfirmed,
            isDirectGroup = group?.isDirect == true,
            currency = group?.currency ?: DEFAULT_CURRENCY,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PayUiState(
            payerAvatar = AvatarAnimal.Fox,
            payeeName = "",
            payeeAvatar = AvatarAnimal.forKey(payeeId),
            groupName = "",
            amountCents = amountCents,
            methods = SamplePayMethods,
            selectedMethodId = SamplePayMethods.first().id,
            isConfirmed = false,
        ),
    )

    fun selectMethod(method: PaymentMethod) {
        selection.update { if (it.isConfirmed) it else it.copy(methodId = method.id) }
    }

    fun confirm() {
        selection.update { it.copy(isConfirmed = true) }
    }

    fun reset() {
        selection.update { it.copy(isConfirmed = false) }
    }
}
