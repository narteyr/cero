package com.crunchy.cero.ui.screens.payconfirm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import com.crunchy.cero.data.repository.GroupRepository
import com.crunchy.cero.data.repository.UserRepository
import com.crunchy.cero.navigation.PayConfirmScreenRoute
import com.crunchy.cero.services.ExpenseService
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
import kotlinx.coroutines.launch

enum class PayConfirmStep { Asking, Yes, NotYet }

data class PayConfirmUiState(
    val payeeName: String,
    val methodName: String,
    val groupName: String,
    val amountCents: Long,
    val step: PayConfirmStep,
    val isDirectGroup: Boolean = false,
    val isSaving: Boolean = false,
    val currency: String = DEFAULT_CURRENCY,
    val recordedNow: Boolean = false,
    val owedCents: Long = amountCents,
) {
    val remainingCents: Long get() = if (step == PayConfirmStep.Yes) (owedCents - amountCents).coerceAtLeast(0L) else owedCents
}

val SamplePayConfirmUiState = PayConfirmUiState(
    payeeName = "Lena",
    methodName = "Revolut",
    groupName = "Flat 4B",
    amountCents = 4150,
    step = PayConfirmStep.Asking,
)

private data class ConfirmProgress(
    val step: PayConfirmStep = PayConfirmStep.Asking,
    val settlementId: String? = null,
    val isSaving: Boolean = false,
    val paidCents: Long? = null,
)

@HiltViewModel(assistedFactory = PayConfirmScreenViewModel.Factory::class)
class PayConfirmScreenViewModel @AssistedInject constructor(
    @Assisted private val route: PayConfirmScreenRoute,
    userRepository: UserRepository,
    groupRepository: GroupRepository,
    private val expenseService: ExpenseService,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: PayConfirmScreenRoute): PayConfirmScreenViewModel
    }

    private val progress = MutableStateFlow(
        if (route.recordNow) ConfirmProgress(step = PayConfirmStep.Yes, isSaving = true) else ConfirmProgress(),
    )

    init {
        if (route.recordNow) {
            viewModelScope.launch {
                expenseService.settleUp(route.groupId, route.payeeId, route.amountCents)
                    .onSuccess { settlement ->
                        progress.value = ConfirmProgress(step = PayConfirmStep.Yes, settlementId = settlement.id)
                    }
                    .onFailure {
                        progress.value = ConfirmProgress()
                    }
            }
        }
    }

    val uiState: StateFlow<PayConfirmUiState> = combine(
        userRepository.getById(route.payeeId),
        groupRepository.getById(route.groupId),
        progress,
    ) { payee, group, progress ->
        PayConfirmUiState(
            payeeName = payee?.userName.orEmpty(),
            methodName = route.methodName,
            groupName = group?.name.orEmpty(),
            amountCents = progress.paidCents ?: route.amountCents,
            owedCents = route.amountCents,
            step = progress.step,
            isDirectGroup = group?.isDirect == true,
            currency = group?.currency ?: DEFAULT_CURRENCY,
            isSaving = progress.isSaving,
            recordedNow = route.recordNow,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PayConfirmUiState(
            payeeName = "",
            methodName = route.methodName,
            groupName = "",
            amountCents = route.amountCents,
            step = if (route.recordNow) PayConfirmStep.Yes else PayConfirmStep.Asking,
            recordedNow = route.recordNow,
        ),
    )

    fun answerYes(paidCents: Long = route.amountCents) {
        if (paidCents <= 0L || progress.value.isSaving || progress.value.settlementId != null) return
        viewModelScope.launch {
            progress.update { it.copy(isSaving = true) }
            expenseService.settleUp(route.groupId, route.payeeId, paidCents)
                .onSuccess { settlement ->
                    progress.value = ConfirmProgress(
                        step = PayConfirmStep.Yes,
                        settlementId = settlement.id,
                        paidCents = paidCents.takeIf { it != route.amountCents },
                    )
                }
                .onFailure {
                    progress.update { it.copy(isSaving = false) }
                }
        }
    }

    fun answerNotYet() {
        progress.update { it.copy(step = PayConfirmStep.NotYet) }
    }

    fun reset() {
        val settlementId = progress.value.settlementId
        viewModelScope.launch {
            if (settlementId != null) expenseService.deleteExpense(settlementId)
            progress.value = ConfirmProgress()
        }
    }
}
