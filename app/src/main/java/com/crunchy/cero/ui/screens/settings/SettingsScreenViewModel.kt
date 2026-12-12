package com.crunchy.cero.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crunchy.cero.data.local.CurrencyPreferences
import com.crunchy.cero.services.UserService
import com.crunchy.cero.ui.components.AvatarAnimal
import com.crunchy.cero.ui.components.avatarAnimal
import com.crunchy.cero.ui.screens.paymentmethods.PaymentMethod
import com.crunchy.cero.ui.screens.paymentmethods.SamplePaymentMethods
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Appearance { System, Dark, Light }

data class SettingsUiState(
    val displayName: String,
    val username: String,
    val avatar: AvatarAnimal,
    val paymentMethods: List<PaymentMethod>,
    val appearance: Appearance,
    val currency: String,
    val paymentReminders: Boolean,
    val appVersion: String,
    val isPickingCurrency: Boolean = false,
) {
    val connectedPaymentCount: Int get() = paymentMethods.count { it.isConnected }
}

val SampleSettingsUiState = SettingsUiState(
    displayName = "Richmond",
    username = "richmond",
    avatar = AvatarAnimal.Fox,
    paymentMethods = SamplePaymentMethods,
    appearance = Appearance.Dark,
    currency = "USD",
    paymentReminders = true,
    appVersion = "1.0",
)

@HiltViewModel
class SettingsScreenViewModel @Inject constructor(
    private val userService: UserService,
    private val currencyPreferences: CurrencyPreferences,
) : ViewModel() {
    private val localState = MutableStateFlow(SampleSettingsUiState)

    val uiState: StateFlow<SettingsUiState> =
        combine(localState, userService.currentUser(), currencyPreferences.homeCurrency) { state, me, home ->
            val withCurrency = state.copy(currency = home)
            if (me == null) withCurrency
            else withCurrency.copy(displayName = me.userName, username = me.userName, avatar = me.avatarAnimal)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SampleSettingsUiState,
        )

    fun setAppearance(appearance: Appearance) {
        localState.update { it.copy(appearance = appearance) }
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

    fun setPaymentReminders(enabled: Boolean) {
        localState.update { it.copy(paymentReminders = enabled) }
    }

    fun signOut() {
        viewModelScope.launch {
            userService.signOut()
        }
    }
}
