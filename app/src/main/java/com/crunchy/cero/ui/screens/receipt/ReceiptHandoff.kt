package com.crunchy.cero.ui.screens.receipt

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ReceiptResult(
    val groupId: String,
    val description: String,
    val currency: String,
    val totalCents: Long,
    val sharesCents: Map<String, Long>,
)

@Singleton
class ReceiptHandoff @Inject constructor() {

    private val pending = MutableStateFlow<ReceiptResult?>(null)
    val result: StateFlow<ReceiptResult?> = pending.asStateFlow()

    fun send(result: ReceiptResult) {
        pending.value = result
    }

    fun consume(result: ReceiptResult) {
        pending.compareAndSet(result, null)
    }
}
