package com.crunchy.cero.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MoneyTest {

    @Test
    fun usdInUsLocale() {
        assertEquals("$1,234.50", formatCents(123450, "USD", Locale.US))
    }

    @Test
    fun smallAmountsKeepTwoDecimals() {
        assertEquals("$0.05", formatCents(5, "USD", Locale.US))
    }

    @Test
    fun euroInGermanLocale() {
        val text = formatCents(123450, "EUR", Locale.GERMANY)
        assertTrue(text, text.startsWith("1.234,50") && text.endsWith("€"))
    }

    @Test
    fun cediShowsItsCode() {
        val text = formatCents(1500, "GHS", Locale.US)
        assertTrue(text, text.contains("15.00") && (text.contains("GHS") || text.contains("GH₵")))
    }

    @Test
    fun unknownCurrencyFallsBackWithoutCrashing() {
        assertTrue(formatCents(100, "XYZ", Locale.US).contains("1.00"))
    }
}
