package com.crunchy.cero.ai

import android.net.Uri

interface ReceiptReader {
    suspend fun read(image: Uri): Result<ScannedReceipt>
}

data class ScannedReceipt(
    val merchant: String?,
    val items: List<ScannedItem>,
    val subtotalCents: Long?,
    val extrasCents: Long,
    val totalCents: Long,
    val currency: String?,
)

data class ScannedItem(
    val name: String,
    val amountCents: Long,
)
