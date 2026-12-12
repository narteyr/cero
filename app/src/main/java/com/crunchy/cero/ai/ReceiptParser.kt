package com.crunchy.cero.ai

import java.text.Normalizer
import kotlin.math.max
import kotlin.math.min

data class OcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val height: Int get() = bottom - top
}

object ReceiptParser {

    private val amountAtEnd = Regex(
        """(-)?\s?(?:GH₵|[€£$₵₦])?\s?(\d{1,3}(?:[.,]\d{3})+|\d+)[.,](\d{2})(?:\s?(?:[€£$₵₦]|[A-Za-z]{1,3}))?\s*$"""
    )

    private val wholeAmountAtEnd = Regex(
        """(-)?\s?(\d{1,3}(?:[ .]\d{3})+|\d+)\s?(?:Ft|FT|ft|Et|HUF|Kč|kr|zł|¥|JPY|KRW|ISK|[A-Z][0-9O]{2})\s*$"""
    )

    private val quantityOnly = Regex("""^\s*\d+\s*[xX×]?\s*$""")

    private val subtotalWords = listOf("subtotal", "sub total", "sub-total", "zwischensumme", "subtotaal", "sous-total", "sous total", "reszosszeg")
    private val totalWords = listOf(
        "total", "totaal", "summe", "amount due", "balance due", "to pay", "importe", "montant",
        "osszesen", "osszeg", "fizetendo",
    )
    private val skipWords = listOf(
        "change", "cash", "card", "visa", "mastercard", "amex", "tendered", "paid", "payment", "rounding",
        "balance", "debit", "credit", "auth", "approved", "wechselgeld", "bar", "rendu",
        "bankkartya", "kartya", "keszpenz", "visszajaro",
    )
    private val extraWords = listOf(
        "tax", "vat", "iva", "tva", "mwst", "btw", "service", "servicio", "tip", "gratuity", "pourboire", "afa",
    )

    private val isoCodes = listOf(
        "EUR", "USD", "GBP", "GHS", "NGN", "KES", "ZAR", "CHF", "CAD", "AUD", "JPY", "CNY", "INR",
        "SEK", "NOK", "DKK", "PLN", "CZK", "HUF", "XOF", "XAF", "EGP", "MAD", "AED",
    )
    private val isoPattern = Regex("""\b(${isoCodes.joinToString("|")})\b""")

    fun parse(lines: List<OcrLine>): ScannedReceipt {
        val rows = groupRows(lines)
        var merchant: String? = null
        var subtotal: Long? = null
        var extras = 0L
        val totals = mutableListOf<Long>()
        val items = mutableListOf<ScannedItem>()
        val allAmounts = mutableListOf<Long>()

        var label: String? = null
        rows.forEachIndexed { index, row ->
            val amount = findAmount(row)
            if (amount == null) {
                if (merchant == null && index < MERCHANT_SEARCH_ROWS && row.count { it.isLetter() } >= 3) {
                    merchant = row.trim()
                }
                label = row.takeIf { it.any(Char::isLetter) }
                return@forEachIndexed
            }
            val cents = amount.cents
            val ownName = row.substring(0, amount.start).trim().trimEnd(':', '-', '.', '*').trim()
            val name = if (ownName.none { it.isLetter() } && label != null) {
                label.orEmpty().trim().trimEnd(':', '-', '.', '*').trim()
            } else {
                ownName
            }
            label = null
            allAmounts += cents
            val lower = normalize(name)
            when {
                subtotalWords.any { lower.looselyContains(it) } -> subtotal = cents
                totalWords.any { lower.looselyContains(it) } -> totals += cents
                skipWords.any { lower.looselyContains(it) } -> Unit
                extraWords.any { lower.containsWord(it) } -> extras += cents
                name.none { it.isLetter() } || quantityOnly.matches(name) -> Unit
                cents < 0 -> extras += cents
                cents > 0 -> items += ScannedItem(name = name, amountCents = cents)
            }
        }

        if (totals.isEmpty()) {
            val repeated = allAmounts.filter { it > 0 }.groupingBy { it }.eachCount().filterValues { it >= 2 }.keys.maxOrNull()
            if (repeated != null && repeated >= (items.maxOfOrNull { it.amountCents } ?: 0L)) {
                totals += repeated
                items.removeAll { it.amountCents == repeated }
            }
        }

        val itemsCents = items.sumOf { it.amountCents }
        val total = totals.maxOrNull()
            ?: subtotal?.let { it + extras }
            ?: (itemsCents + extras)
        return ScannedReceipt(
            merchant = merchant,
            items = items,
            subtotalCents = subtotal,
            extrasCents = extras,
            totalCents = total,
            currency = detectCurrency(rows.joinToString("\n")),
        )
    }

    fun groupRows(lines: List<OcrLine>): List<String> {
        val rows = mutableListOf<MutableList<OcrLine>>()
        lines.filter { it.text.isNotBlank() }
            .sortedBy { it.top + it.bottom }
            .forEach { line ->
                val row = rows.lastOrNull()
                if (row != null && row.any { overlapsVertically(it, line) }) row += line else rows += mutableListOf(line)
            }
        return rows.map { row -> row.sortedBy { it.left }.joinToString(" ") { it.text.trim() } }
    }

    fun detectCurrency(text: String): String? {
        isoPattern.find(text.uppercase())?.let { return it.value }
        return when {
            forintMark.containsMatchIn(text) -> "HUF"
            text.contains("€") -> "EUR"
            text.contains("£") -> "GBP"
            text.contains("₵") || text.contains("GH¢") -> "GHS"
            text.contains("₦") -> "NGN"
            else -> null
        }
    }

    private fun overlapsVertically(a: OcrLine, b: OcrLine): Boolean {
        val overlap = min(a.bottom, b.bottom) - max(a.top, b.top)
        val smaller = min(a.height, b.height)
        return smaller > 0 && overlap * 2 >= smaller
    }

    private class Amount(val cents: Long, val start: Int)

    private val forintMark = Regex("""\d\s?(Ft|FT|Et)\b""")

    private fun findAmount(row: String): Amount? {
        amountAtEnd.find(row)?.let { match ->
            val whole = match.groupValues[2].filter { it.isDigit() }.toLong()
            val cents = whole * 100 + match.groupValues[3].toLong()
            return Amount(if (match.groupValues[1] == "-") -cents else cents, match.range.first)
        }
        wholeAmountAtEnd.find(row)?.let { match ->
            val cents = match.groupValues[2].filter { it.isDigit() }.toLong() * 100
            return Amount(if (match.groupValues[1] == "-") -cents else cents, match.range.first)
        }
        return null
    }

    private fun String.looselyContains(word: String): Boolean {
        if (word.length < FUZZY_MIN_LENGTH) return containsWord(word)
        val letters = filter { it.isLetter() }
        val target = word.filter { it.isLetter() }
        val allowed = if (target.length >= 8) 2 else 1
        return approximateSubstringDistance(letters, target) <= allowed
    }

    private fun approximateSubstringDistance(text: String, word: String): Int {
        var previous = IntArray(text.length + 1)
        for (i in 1..word.length) {
            val current = IntArray(text.length + 1)
            current[0] = i
            for (j in 1..text.length) {
                val cost = if (word[i - 1] == text[j - 1]) 0 else 1
                current[j] = minOf(previous[j - 1] + cost, previous[j] + 1, current[j - 1] + 1)
            }
            previous = current
        }
        return previous.min()
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("""\p{Mn}+"""), "")

    private fun String.containsWord(word: String): Boolean =
        Regex("""(^|[^\p{L}])${Regex.escape(word)}($|[^\p{L}])""").containsMatchIn(this)

    private const val MERCHANT_SEARCH_ROWS = 5
    private const val FUZZY_MIN_LENGTH = 5
}
