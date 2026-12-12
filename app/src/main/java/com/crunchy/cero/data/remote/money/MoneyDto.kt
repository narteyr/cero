package com.crunchy.cero.data.remote.money

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RatesResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("timestamp") val timestamp: Long? = null,
    @SerialName("base") val base: String? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("rates") val rates: Map<String, Double> = emptyMap(),
    @SerialName("error") val error: FixerError? = null,
)

@Serializable
data class SymbolsResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("symbols") val symbols: Map<String, String> = emptyMap(),
    @SerialName("error") val error: FixerError? = null,
)

@Serializable
data class FixerError(
    @SerialName("code") val code: Int,
    @SerialName("type") val type: String? = null,
    @SerialName("info") val info: String? = null,
)
