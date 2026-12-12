package com.crunchy.cero.services.payments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentLinksTest {

    private fun link(methodId: String, handle: String, cents: Long = 4150, currency: String = "USD", note: String = "Cero · Flat 4B") =
        PaymentLinks.build(PaymentRequest(methodId, handle, cents, currency, note))

    @Test
    fun venmoOpensTheAppWithEverythingFilledIn() {
        val l = link("venmo", "@lena-k")!!
        assertEquals("com.venmo", l.appPackage)
        assertEquals("venmo://paycharge?txn=pay&amount=41.50&note=Cero+%C2%B7+Flat+4B&recipients=lena-k", l.appUri)
        assertEquals("https://venmo.com/lena-k?txn=pay&amount=41.50&note=Cero+%C2%B7+Flat+4B", l.webUrl)
    }

    @Test
    fun paypalCarriesAmountAndCurrency() {
        assertEquals("https://www.paypal.me/lenak/41.50EUR", link("paypal", "lenak", currency = "EUR")!!.webUrl)
    }

    @Test
    fun cashAppKeepsTheCashtag() {
        assertEquals("https://cash.app/\$lena/41.50", link("cashapp", "\$lena")!!.webUrl)
    }

    @Test
    fun europeanApps() {
        assertEquals("https://monzo.me/lena/41.50?d=Cero+%C2%B7+Flat+4B", link("monzo", "lena", currency = "GBP")!!.webUrl)
        assertEquals("https://bunq.me/lena/41.50/Cero%20%C2%B7%20Flat%204B", link("bunq", "lena", currency = "EUR")!!.webUrl)
        val revolut = link("revolut", "@lena.k")!!
        assertEquals("https://revolut.me/lena.k", revolut.webUrl)
        assertFalse(revolut.prefillsAmount)
        assertEquals("https://wise.com/pay/me/lenak", link("wise", "lenak")!!.webUrl)
    }

    @Test
    fun amountsKeepTwoDecimals() {
        assertEquals("https://cash.app/\$lena/5.00", link("cashapp", "lena", cents = 500)!!.webUrl)
        assertEquals("https://cash.app/\$lena/0.07", link("cashapp", "lena", cents = 7)!!.webUrl)
    }

    @Test
    fun rejectsWhatCannotBePaid() {
        assertNull(link("cash", "lena"))
        assertNull(link("paypal", "  @ "))
        assertNull(link("paypal", "lena", cents = 0))
        assertTrue(PaymentLinks.supports("bunq"))
        assertFalse(PaymentLinks.supports("zelle"))
    }
}
