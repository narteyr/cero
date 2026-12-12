package com.crunchy.cero.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.crunchy.cero.data.local.entity.ExchangeRate
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {
    @Query("SELECT * FROM ExchangeRates")
    fun observeAll(): Flow<List<ExchangeRate>>

    @Query("SELECT * FROM ExchangeRates")
    suspend fun getAll(): List<ExchangeRate>

    @Query("SELECT MAX(fetchedAt) FROM ExchangeRates")
    suspend fun lastFetchedAt(): Long?

    @Upsert
    suspend fun upsertAll(rates: List<ExchangeRate>)

    @Query("DELETE FROM ExchangeRates")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(rates: List<ExchangeRate>) {
        deleteAll()
        upsertAll(rates)
    }
}
