package com.crunchy.cero.data.remote.money

import retrofit2.http.GET
import retrofit2.http.Query

interface MoneyAPI {

    @GET("api/latest")
    suspend fun latestRates(
        @Query("access_key") accessKey: String,
        @Query("base") base: String? = null,
        @Query("symbols") symbols: String? = null,
    ): RatesResponse

    @GET("api/symbols")
    suspend fun symbols(
        @Query("access_key") accessKey: String,
    ): SymbolsResponse
}
