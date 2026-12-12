package com.crunchy.cero.ai.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountsTest {

    private fun read(text: String): Triple<Long, Boolean, Int>? =
        Amounts.find(text)?.let { Triple(it.cents.toLong(), it.hasPrefix, it.decimals) }

    @Test
    fun repairsCommonMisreads() {
        assertEquals(Triple(476L, true, 2), read("Coffee S4 76"))
        assertEquals(Triple(1050L, false, 2), read("Tip 1o.50"))
        assertEquals(Triple(2400L, true, 2), read("Total \$24 00"))
    }

    @Test
    fun readsPricesWithoutLeadingZeroAndRand() {
        assertEquals(Triple(79L, false, 2), read("Milk .79 B"))
        assertEquals(Triple(-2000L, true, 2), read("Discount -R20.00"))
        assertEquals(Triple(26825L, true, 2), read("R268.25"))
        assertEquals(Triple(1250L, false, 2), read("Bread 12,50"))
    }

    @Test
    fun rejectsIdsAndMaskedNumbers() {
        assertNull(read("ID 0123"))
        assertNull(read("Card ****1234"))
    }

    @Test
    fun detectsCediFromGhc() {
        assertEquals("GHS", Amounts.detectCurrency("TOTAL (GHC) 45.00"))
    }
}
