package com.crunchy.cero.ui.screens.paymentmethods

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class PaymentMethod(
    val id: String,
    val name: String,
    val badge: String,
    val handle: String?,
) {
    val isConnected: Boolean get() = handle != null
}

data class PaymentMethodsUiState(
    val query: String,
    val connected: List<PaymentMethod>,
    val available: List<PaymentMethod>,
) {
    val isEmpty: Boolean get() = connected.isEmpty() && available.isEmpty()
}

val SamplePaymentMethods = listOf(
    PaymentMethod("venmo", "Venmo", "V", "@richmond-t"),
    PaymentMethod("paypal", "PayPal", "P", "richmondt"),
    PaymentMethod("cashapp", "Cash App", "$", null),
    PaymentMethod("zelle", "Zelle", "Z", null),
    PaymentMethod("applecash", "Apple Cash", "A", null),
    PaymentMethod("revolut", "Revolut", "R", null),
    PaymentMethod("wise", "Wise", "W", null),
    PaymentMethod("momo", "MTN MoMo", "M", null),
)

fun PaymentMethodsUiState(query: String, methods: List<PaymentMethod>): PaymentMethodsUiState {
    val term = query.trim()
    val matches = if (term.isEmpty()) methods else methods.filter { it.name.contains(term, ignoreCase = true) }
    return PaymentMethodsUiState(
        query = query,
        connected = matches.filter { it.isConnected },
        available = matches.filterNot { it.isConnected },
    )
}

val SamplePaymentMethodsUiState = PaymentMethodsUiState(query = "", methods = SamplePaymentMethods)

@HiltViewModel
class PaymentMethodsScreenViewModel @Inject constructor() : ViewModel() {

    private val query = MutableStateFlow("")
    private val methods = MutableStateFlow(SamplePaymentMethods)

    val uiState: StateFlow<PaymentMethodsUiState> = combine(query, methods) { query, methods ->
        PaymentMethodsUiState(query, methods)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SamplePaymentMethodsUiState,
    )

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }
}
