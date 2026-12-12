package com.crunchy.cero.services.payments

import java.math.BigDecimal
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class PaymentRequest(
    val methodId: String,
    val handle: String,
    val amountCents: Long,
    val currency: String,
    val note: String,
)

data class PaymentLink(
    val appPackage: String,
    val appUri: String,
    val webUrl: String,
    val prefillsAmount: Boolean,
)

object PaymentLinks {

    fun supports(methodId: String): Boolean = methodId in builders

    fun build(request: PaymentRequest): PaymentLink? {
        val handle = request.handle.trim().trimStart('@', '$').trim()
        if (handle.isEmpty() || request.amountCents <= 0) return null
        val builder = builders[request.methodId] ?: return null
        return builder(request.copy(handle = handle))
    }

    private val builders: Map<String, (PaymentRequest) -> PaymentLink> = mapOf(
        "venmo" to { r ->
            val query = "txn=pay&amount=${amount(r)}&note=${encode(r.note)}"
            PaymentLink(
                appPackage = "com.venmo",
                appUri = "venmo://paycharge?$query&recipients=${encode(r.handle)}",
                webUrl = "https://venmo.com/${path(r.handle)}?$query",
                prefillsAmount = true,
            )
        },
        "paypal" to { r ->
            val url = "https://www.paypal.me/${path(r.handle)}/${amount(r)}${r.currency}"
            PaymentLink("com.paypal.android.p2pmobile", url, url, prefillsAmount = true)
        },
        "cashapp" to { r ->
            val url = "https://cash.app/\$${path(r.handle)}/${amount(r)}"
            PaymentLink("com.squareup.cash", url, url, prefillsAmount = true)
        },
        "revolut" to { r ->
            val url = "https://revolut.me/${path(r.handle)}"
            PaymentLink("com.revolut.revolut", url, url, prefillsAmount = false)
        },
        "wise" to { r ->
            val url = "https://wise.com/pay/me/${path(r.handle)}"
            PaymentLink("com.transferwise.android", url, url, prefillsAmount = false)
        },
        "monzo" to { r ->
            val url = "https://monzo.me/${path(r.handle)}/${amount(r)}?d=${encode(r.note)}"
            PaymentLink("co.uk.getmondo", url, url, prefillsAmount = true)
        },
        "bunq" to { r ->
            val url = "https://bunq.me/${path(r.handle)}/${amount(r)}/${path(r.note)}"
            PaymentLink("com.bunq.android", url, url, prefillsAmount = true)
        },
    )

    private fun amount(r: PaymentRequest): String = BigDecimal.valueOf(r.amountCents, 2).toPlainString()

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun path(value: String): String = encode(value).replace("+", "%20")
}
