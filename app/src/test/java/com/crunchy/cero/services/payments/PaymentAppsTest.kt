package com.crunchy.cero.services.payments

import com.crunchy.cero.data.local.entity.PaymentHandle
import com.crunchy.cero.ui.screens.pay.payMethodsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentAppsTest {

    private fun app(id: String) = PaymentApps.find(id)!!

    @Test
    fun cleaningStripsPrefixesPeopleType() {
        assertEquals("lena", app("paypal").clean(" paypal.me/lena "))
        assertEquals("lena", app("cashapp").clean("\$lena"))
        assertEquals("lena-k", app("venmo").clean("@lena-k"))
        assertEquals("lena.k", app("revolut").clean("revolut.me/lena.k"))
    }

    @Test
    fun validationFollowsEachAppsRules() {
        assertTrue(app("venmo").isValid("@lena-k1"))
        assertFalse(app("venmo").isValid("ab"))
        assertTrue(app("cashapp").isValid("\$lena"))
        assertFalse(app("cashapp").isValid("\$1lena"))
        assertFalse(app("paypal").isValid("lena k"))
        assertFalse(app("bunq").isValid(""))
    }

    @Test
    fun payListHidesAppsThatCannotPayInTheGroupCurrency() {
        val handles = listOf(
            PaymentHandle("u1", "venmo", "lena"),
            PaymentHandle("u1", "paypal", "lena"),
            PaymentHandle("u1", "monzo", "lena"),
            PaymentHandle("u1", "revolut", "lena", isDeleted = true),
        )
        assertEquals(listOf("venmo", "paypal"), payMethodsFor(handles, "USD").map { it.id })
        assertEquals(listOf("paypal"), payMethodsFor(handles, "EUR").map { it.id })
        assertEquals(listOf("paypal", "monzo"), payMethodsFor(handles, "GBP").map { it.id })
    }
}
