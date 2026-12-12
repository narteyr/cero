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
import com.crunchy.cero.data.repository.PaymentHandleRepository
import com.crunchy.cero.services.UserService
import com.crunchy.cero.services.payments.PaymentApp
import com.crunchy.cero.services.payments.PaymentApps
import com.crunchy.cero.services.sync.SyncService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

val SamplePaymentMethods = PaymentApps.all.map { app ->
    PaymentMethod(app.id, app.name, app.badge, if (app.id == "paypal") "richmondt" else null)
}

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

data class HandleEditor(
    val app: PaymentApp,
    val draft: String,
    val hasSaved: Boolean,
    val showError: Boolean = false,
) {
    val cleaned: String get() = app.clean(draft)
    val isValid: Boolean get() = app.isValid(draft)
    val preview: String? get() = cleaned.takeIf { it.isNotEmpty() }?.let { app.handlePrefix + it }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PaymentMethodsScreenViewModel @Inject constructor(
    userService: UserService,
    private val repository: PaymentHandleRepository,
    private val syncService: SyncService,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val editorState = MutableStateFlow<HandleEditor?>(null)
    val editor: StateFlow<HandleEditor?> = editorState

    private val me = userService.currentUser().map { it?.id }

    private val methods = me.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getForUser(id)
    }.map { handles ->
        val byMethod = handles.associateBy { it.methodId }
        PaymentApps.all.map { app -> PaymentMethod(app.id, app.name, app.badge, byMethod[app.id]?.handle) }
    }

    val uiState: StateFlow<PaymentMethodsUiState> = combine(query, methods) { query, methods ->
        PaymentMethodsUiState(query, methods)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PaymentMethodsUiState(query = "", methods = emptyList()),
    )

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun openEditor(method: PaymentMethod) {
        val app = PaymentApps.find(method.id) ?: return
        editorState.value = HandleEditor(app = app, draft = method.handle.orEmpty(), hasSaved = method.handle != null)
    }

    fun onDraftChange(draft: String) {
        editorState.update { it?.copy(draft = draft.take(MAX_HANDLE_LENGTH), showError = false) }
    }

    fun closeEditor() {
        editorState.value = null
    }

    fun saveHandle() {
        val editor = editorState.value ?: return
        if (!editor.isValid) {
            editorState.value = editor.copy(showError = true)
            return
        }
        viewModelScope.launch {
            val id = me.first() ?: return@launch
            repository.save(id, editor.app.id, editor.cleaned)
            syncService.requestPush()
            editorState.value = null
        }
    }

    fun removeHandle() {
        val editor = editorState.value ?: return
        viewModelScope.launch {
            val id = me.first() ?: return@launch
            repository.remove(id, editor.app.id)
            syncService.requestPush()
            editorState.value = null
        }
    }
}

private const val MAX_HANDLE_LENGTH = 64
