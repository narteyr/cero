package com.crunchy.cero.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Currency
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private val Context.currencyDataStore by preferencesDataStore(name = "currency_preferences")

@Singleton
class CurrencyPreferences @Inject constructor(@ApplicationContext private val context: Context) {

    private val homeKey = stringPreferencesKey("home_currency")

    val homeCurrency: Flow<String> =
        context.currencyDataStore.data.map { prefs -> prefs[homeKey] ?: localeCurrency() }

    suspend fun currentHomeCurrency(): String = homeCurrency.first()

    suspend fun setHomeCurrency(code: String) {
        context.currencyDataStore.edit { prefs -> prefs[homeKey] = code }
    }

    private fun localeCurrency(): String =
        runCatching { Currency.getInstance(Locale.getDefault()).currencyCode }.getOrNull() ?: DEFAULT_CURRENCY
}
