package com.crunchy.cero.ui.screens.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.BuildConfig
import com.crunchy.cero.data.local.Appearance
import com.crunchy.cero.data.local.AppearancePreferences
import com.crunchy.cero.data.local.CurrencyPreferences
import com.crunchy.cero.data.repository.PaymentHandleRepository
import com.crunchy.cero.exceptions.UnsettledBalancesException
import com.crunchy.cero.exceptions.toMessageRes
import com.crunchy.cero.services.BalanceService
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.payments.PaymentApps
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.userAvatar
import com.crunchy.cero.ui.components.UserAvatar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DeleteAccountDialog {
    data object Confirm : DeleteAccountDialog
    data class Unsettled(val openBalances: Int) : DeleteAccountDialog
}

data class SettingsUiState(
    val displayName: String,
    val username: String,
    val avatar: UserAvatar,
    val connectedPaymentCount: Int,
    val appearance: Appearance,
    val currency: String,
    val appVersion: String,
    val isPickingCurrency: Boolean = false,
    val deleteDialog: DeleteAccountDialog? = null,
    val isDeleting: Boolean = false,
    @StringRes val deleteErrorRes: Int? = null,
)

val SampleSettingsUiState = SettingsUiState(
    displayName = "Richmond",
    username = "richmond",
    avatar = UserAvatar(AvatarAnimal.Fox),
    connectedPaymentCount = 1,
    appearance = Appearance.Dark,
    currency = "USD",
    appVersion = "1.0",
)

private data class LocalSettingsState(
    val isPickingCurrency: Boolean = false,
    val deleteDialog: DeleteAccountDialog? = null,
    val isDeleting: Boolean = false,
    @StringRes val deleteErrorRes: Int? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsScreenViewModel @Inject constructor(
    private val userService: UserService,
    private val currencyPreferences: CurrencyPreferences,
    private val appearancePreferences: AppearancePreferences,
    private val balanceService: BalanceService,
    paymentHandleRepository: PaymentHandleRepository,
) : ViewModel() {
    private val localState = MutableStateFlow(LocalSettingsState())

    private val me = userService.currentUser()

    private val connectedCount = me.flatMapLatest { user ->
        if (user == null) flowOf(0)
        else paymentHandleRepository.getForUser(user.id).map { handles ->
            handles.count { handle -> PaymentApps.all.any { it.id == handle.methodId } }
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        localState,
        me,
        currencyPreferences.homeCurrency,
        appearancePreferences.appearance,
        connectedCount,
    ) { local, user, home, appearance, connected ->
        SettingsUiState(
            displayName = user?.userName.orEmpty(),
            username = user?.userName.orEmpty(),
            avatar = user?.userAvatar ?: UserAvatar(AvatarAnimal.Fox),
            connectedPaymentCount = connected,
            appearance = appearance,
            currency = home,
            appVersion = BuildConfig.VERSION_NAME,
            isPickingCurrency = local.isPickingCurrency,
            deleteDialog = local.deleteDialog,
            isDeleting = local.isDeleting,
            deleteErrorRes = local.deleteErrorRes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SampleSettingsUiState.copy(displayName = "", username = "", connectedPaymentCount = 0),
    )

    fun setAppearance(appearance: Appearance) {
        viewModelScope.launch { appearancePreferences.setAppearance(appearance) }
    }

    fun openCurrencyPicker() {
        localState.update { it.copy(isPickingCurrency = true) }
    }

    fun closeCurrencyPicker() {
        localState.update { it.copy(isPickingCurrency = false) }
    }

    fun setHomeCurrency(code: String) {
        localState.update { it.copy(isPickingCurrency = false) }
        viewModelScope.launch { currencyPreferences.setHomeCurrency(code) }
    }

    fun signOut() {
        viewModelScope.launch {
            userService.signOut()
        }
    }

    fun requestDeleteAccount() {
        viewModelScope.launch {
            val open = balanceService.myNetByGroup().first().count { (_, cents) -> cents != 0L }
            val dialog = if (open > 0) DeleteAccountDialog.Unsettled(open) else DeleteAccountDialog.Confirm
            localState.update { it.copy(deleteDialog = dialog, deleteErrorRes = null) }
        }
    }

    fun dismissDeleteDialog() {
        if (localState.value.isDeleting) return
        localState.update { it.copy(deleteDialog = null, deleteErrorRes = null) }
    }

    fun confirmDeleteAccount() {
        if (localState.value.isDeleting) return
        localState.update { it.copy(isDeleting = true, deleteErrorRes = null) }
        viewModelScope.launch {
            userService.deleteAccount()
                .onSuccess { localState.update { it.copy(isDeleting = false, deleteDialog = null) } }
                .onFailure { error ->
                    localState.update {
                        if (error is UnsettledBalancesException) {
                            it.copy(isDeleting = false, deleteDialog = DeleteAccountDialog.Unsettled(0))
                        } else {
                            it.copy(isDeleting = false, deleteErrorRes = error.toMessageRes())
                        }
                    }
                }
        }
    }
}
