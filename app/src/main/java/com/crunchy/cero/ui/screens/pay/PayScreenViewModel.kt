package com.crunchy.cero.ui.screens.pay

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.local.entity.PaymentHandle
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.PaymentHandleRepository
import com.crunchy.cero.services.payments.PaymentApps
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.payments.LaunchResult
import com.crunchy.cero.services.payments.PaymentLink
import com.crunchy.cero.services.payments.PaymentLinks
import com.crunchy.cero.services.payments.PaymentRequest
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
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
    val payerAvatar: UserAvatar,
    val payeeName: String,
    val payeeAvatar: UserAvatar,
    val groupName: String,
    val amountCents: Long,
    val methods: List<PaymentMethod>,
    val selectedMethodId: String,
    val isConfirmed: Boolean,
    val isDirectGroup: Boolean = false,
    val currency: String = DEFAULT_CURRENCY,
    val openFailedFor: String? = null,
    val payeeHasNoApps: Boolean = false,
) {
    val selectedMethod: PaymentMethod get() = methods.first { it.id == selectedMethodId }
}

val CashMethod = PaymentMethod(CASH_METHOD_ID, "Cash", "$", null)

fun payMethodsFor(handles: List<PaymentHandle>, currency: String): List<PaymentMethod> {
    val byMethod = handles.filter { !it.isDeleted }.associateBy { it.methodId }
    return PaymentApps.all
        .filter { it.accepts(currency) }
        .mapNotNull { app -> byMethod[app.id]?.let { PaymentMethod(app.id, app.name, app.badge, it.handle) } }
}

val SamplePayMethods = listOf(
    PaymentMethod("revolut", "Revolut", "R", "@lena.k"),
    PaymentMethod("paypal", "PayPal", "P", "lena.k"),
    PaymentMethod(CASH_METHOD_ID, "Cash", "$", null),
)

val SamplePayUiState = PayUiState(
    payerAvatar = UserAvatar(AvatarAnimal.Fox),
    payeeName = "Lena",
    payeeAvatar = UserAvatar(AvatarAnimal.Frog),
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
    paymentHandleRepository: PaymentHandleRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("groupId") groupId: String,
            @Assisted("payeeId") payeeId: String,
            amountCents: Long,
        ): PayScreenViewModel
    }

    private val selection = MutableStateFlow(Selection(methodId = null))

    private val payeeHandles = paymentHandleRepository.getForUser(payeeId)

    private data class Selection(val methodId: String?, val isConfirmed: Boolean = false, val openFailedFor: String? = null)

    val uiState: StateFlow<PayUiState> = combine(
        userService.currentUser(),
        userRepository.getById(payeeId),
        groupRepository.getById(groupId),
        selection,
        payeeHandles,
    ) { me, payee, group, selection, handles ->
        val currency = group?.currency ?: DEFAULT_CURRENCY
        val apps = payMethodsFor(handles, currency)
        val methods = apps + CashMethod
        val selectedId = selection.methodId?.takeIf { id -> methods.any { it.id == id } } ?: methods.first().id
        PayUiState(
            payerAvatar = me?.userAvatar ?: UserAvatar(AvatarAnimal.Fox),
            payeeName = payee?.userName.orEmpty(),
            payeeAvatar = payee?.userAvatar ?: UserAvatar.forKey(payeeId),
            groupName = group?.name.orEmpty(),
            amountCents = amountCents,
            methods = methods,
            selectedMethodId = selectedId,
            isConfirmed = selection.isConfirmed,
            isDirectGroup = group?.isDirect == true,
            currency = currency,
            openFailedFor = selection.openFailedFor,
            payeeHasNoApps = apps.isEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PayUiState(
            payerAvatar = UserAvatar(AvatarAnimal.Fox),
            payeeName = "",
            payeeAvatar = UserAvatar.forKey(payeeId),
            groupName = "",
            amountCents = amountCents,
            methods = listOf(CashMethod),
            selectedMethodId = CASH_METHOD_ID,
            isConfirmed = false,
        ),
    )

    fun selectMethod(method: PaymentMethod) {
        selection.update { if (it.isConfirmed) it else it.copy(methodId = method.id, openFailedFor = null) }
    }

    fun confirm() {
        selection.update { it.copy(isConfirmed = true, openFailedFor = null) }
    }

    fun paymentLink(note: String): PaymentLink? {
        val state = uiState.value
        val method = state.selectedMethod
        val handle = method.handle ?: return null
        return PaymentLinks.build(PaymentRequest(method.id, handle, state.amountCents, state.currency, note))
    }

    fun onLaunchResult(result: LaunchResult) {
        if (result == LaunchResult.Failed) {
            selection.update { it.copy(isConfirmed = false, openFailedFor = uiState.value.selectedMethod.name) }
        }
    }

    fun reset() {
        selection.update { it.copy(isConfirmed = false, openFailedFor = null) }
    }

    fun resetAfterLeaving() {
        viewModelScope.launch {
            delay(RESET_AFTER_LEAVING_MS)
            reset()
        }
    }
}

private const val RESET_AFTER_LEAVING_MS = 600L
