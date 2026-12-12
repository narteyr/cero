package com.crunchy.cero.data.remote

import com.crunchy.cero.data.local.entity.PaymentHandle
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable
data class PaymentHandleDto(
    @SerialName("user_id") val userId: String,
    @SerialName("method_id") val methodId: String,
    @SerialName("handle") val handle: String,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean,
) {
    fun toEntity(): PaymentHandle = PaymentHandle(
        userId = userId,
        methodId = methodId,
        handle = handle,
        updatedAt = updatedAt,
        isDeleted = isDeleted,
        isSynced = true,
    )
}

fun PaymentHandle.toDto(): PaymentHandleDto = PaymentHandleDto(userId, methodId, handle, updatedAt, isDeleted)

interface PaymentHandlesApi {
    suspend fun upsert(handle: PaymentHandleDto)
    suspend fun visibleHandles(limit: Long): List<PaymentHandleDto>
}

class PaymentHandlesApiImpl @Inject constructor(private val supabase: SupabaseClient) : PaymentHandlesApi {

    override suspend fun upsert(handle: PaymentHandleDto) {
        supabase.from("payment_handles").upsert(handle) {
            onConflict = "user_id,method_id"
            defaultToNull = false
        }
    }

    override suspend fun visibleHandles(limit: Long): List<PaymentHandleDto> =
        supabase.from("payment_handles").select(Columns.list(COLUMNS)) {
            limit(limit)
        }.decodeList<PaymentHandleDto>()

    private companion object {
        val COLUMNS = listOf("user_id", "method_id", "handle", "updated_at", "is_deleted")
    }
}
