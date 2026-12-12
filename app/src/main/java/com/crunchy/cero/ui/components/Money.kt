package com.crunchy.cero.ui.components

import com.crunchy.cero.data.local.entity.DEFAULT_CURRENCY
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

fun formatCents(
    cents: Long,
    currency: String = DEFAULT_CURRENCY,
    locale: Locale = Locale.getDefault(),
): String {
    val format = NumberFormat.getCurrencyInstance(locale)
    runCatching { Currency.getInstance(currency) }.getOrNull()?.let { format.currency = it }
    format.minimumFractionDigits = 2
    format.maximumFractionDigits = 2
    return format.format(BigDecimal.valueOf(cents, 2))
}

fun currencySymbol(currency: String = DEFAULT_CURRENCY, locale: Locale = Locale.getDefault()): String =
    runCatching { Currency.getInstance(currency).getSymbol(locale) }.getOrDefault(currency)

fun formatRate(rate: Double): String = DecimalFormat("#,##0.####").format(rate)
