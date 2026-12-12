package com.crunchy.cero.data.repository

import com.crunchy.cero.BuildConfig
import com.crunchy.cero.data.local.dao.ExchangeRateDao
import com.crunchy.cero.data.local.entity.ExchangeRate
import com.crunchy.cero.data.money.CurrencyConverter
import com.crunchy.cero.data.remote.money.MoneyAPI
import com.crunchy.cero.exceptions.RatesUnavailableException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RatesRepository @Inject constructor(
    private val moneyAPI: MoneyAPI,
    private val exchangeRateDao: ExchangeRateDao,
) {

    fun observeRates(): Flow<Map<String, Double>> =
        exchangeRateDao.observeAll().map { rates -> rates.associate { it.currency to it.perEur } }

    suspend fun rate(from: String, to: String): Double? =
        CurrencyConverter.rate(from, to, exchangeRateDao.getAll().associate { it.currency to it.perEur })

    suspend fun refreshIfStale(maxAgeMillis: Long = MAX_AGE_MILLIS): Result<Unit> {
        val last = exchangeRateDao.lastFetchedAt() ?: 0L
        if (System.currentTimeMillis() - last < maxAgeMillis) return Result.success(Unit)
        return refresh()
    }

    suspend fun refresh(): Result<Unit> {
        val response = try {
            moneyAPI.latestRates(accessKey = BuildConfig.FIXER_API_KEY)
        } catch (e: IOException) {
            return Result.failure(e)
        } catch (e: HttpException) {
            return Result.failure(RatesUnavailableException("http ${e.code()}"))
        } catch (e: SerializationException) {
            return Result.failure(RatesUnavailableException("bad response"))
        }
        if (!response.success || response.rates.isEmpty()) {
            return Result.failure(RatesUnavailableException(response.error?.type))
        }
        val now = System.currentTimeMillis()
        exchangeRateDao.replaceAll(
            (response.rates + (EUR to 1.0)).map { (code, perEur) -> ExchangeRate(code, perEur, now) }
        )
        return Result.success(Unit)
    }

    private companion object {
        const val EUR = "EUR"
        const val MAX_AGE_MILLIS = 12 * 60 * 60 * 1000L
    }
}
