package com.crunchy.cero.data.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyConverterTest {

    private val perEur = mapOf("EUR" to 1.0, "USD" to 1.10, "GHS" to 13.20)

    @Test
    fun sameCurrencyRateIsOne() {
        assertEquals(1.0, CurrencyConverter.rate("USD", "USD", perEur)!!, 0.0)
    }

    @Test
    fun crossRateGoesThroughEur() {
        assertEquals(12.0, CurrencyConverter.rate("USD", "GHS", perEur)!!, 1e-9)
    }

    @Test
    fun unknownCurrencyHasNoRate() {
        assertNull(CurrencyConverter.rate("USD", "XYZ", perEur))
    }

    @Test
    fun convertRoundsHalfUp() {
        assertEquals(1235L, CurrencyConverter.convert(1000, 1.2345))
        assertEquals(12000L, CurrencyConverter.convert(1000, 12.0))
    }

    @Test
    fun convertedSharesAddUpToConvertedTotal() {
        val shares = mapOf("a" to 334L, "b" to 333L, "c" to 333L)
        val rate = 1.37
        val total = CurrencyConverter.convert(1000, rate)
        val converted = CurrencyConverter.convertShares(shares, rate, total)
        assertEquals(total, converted.values.sum())
        assertEquals(setOf("a", "b", "c"), converted.keys)
    }

    @Test
    fun leftoverCentGoesToLargestRemainder() {
        val converted = CurrencyConverter.convertShares(mapOf("a" to 1L, "b" to 2L), 0.5, 2L)
        assertEquals(mapOf("a" to 1L, "b" to 1L), converted)
    }
}
