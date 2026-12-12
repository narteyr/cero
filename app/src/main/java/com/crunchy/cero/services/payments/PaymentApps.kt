package com.crunchy.cero.services.payments

data class PaymentApp(
    val id: String,
    val name: String,
    val badge: String,
    val handlePrefix: String,
    val currencies: Set<String>?,
    val handlePattern: Regex,
) {
    fun accepts(currency: String): Boolean = currencies == null || currency in currencies

    fun clean(raw: String): String = raw.trim().removePrefix(handlePrefix.trim()).trimStart('@', '$').trim()

    fun isValid(raw: String): Boolean = handlePattern.matches(clean(raw))
}

object PaymentApps {

    val all: List<PaymentApp> = listOf(
        PaymentApp("venmo", "Venmo", "V", "@", setOf("USD"), Regex("[A-Za-z0-9_-]{5,30}")),
        PaymentApp("paypal", "PayPal", "P", "paypal.me/", null, Regex("[A-Za-z0-9]{1,20}")),
        PaymentApp("cashapp", "Cash App", "$", "$", setOf("USD"), Regex("[A-Za-z][A-Za-z0-9]{0,19}")),
        PaymentApp("revolut", "Revolut", "R", "revolut.me/", null, Regex("[A-Za-z0-9._-]{2,32}")),
        PaymentApp("wise", "Wise", "W", "wise.com/pay/me/", null, Regex("[A-Za-z0-9._-]{2,40}")),
        PaymentApp("monzo", "Monzo", "M", "monzo.me/", setOf("GBP"), Regex("[A-Za-z0-9._-]{2,40}")),
        PaymentApp("bunq", "bunq", "b", "bunq.me/", null, Regex("[A-Za-z0-9._-]{2,40}")),
    )

    private val byId = all.associateBy { it.id }

    fun find(id: String): PaymentApp? = byId[id]
}
