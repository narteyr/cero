package com.crunchy.cero.ai.model

import java.math.BigInteger

data class Amount(
    val cents: BigInteger,
    val start: Int,
    val decimals: Int,
    val grouped: Boolean,
    val hasSuffix: Boolean,
    val hasPrefix: Boolean,
)

object Amounts {

    private const val WS = "[ \\t\\n\\r\\u000C\\u000B]"
    private const val DIGIT = "[0-9]"
    private const val NUMBER = "$DIGIT{1,3}(?:[., ]$DIGIT{3})+(?:[.,]$DIGIT{1,2})?|$DIGIT+(?:[.,]$DIGIT{1,2})?|\\.$DIGIT{2}(?!$DIGIT)"
    private const val PREFIX = "(?:GH₵|GH¢|Rp\\.?|RP\\.?|IDR|USD|EUR|HUF|GHS|(?<![A-Za-z])R(?=$DIGIT)|[€£$₵₦¥])"
    private const val SUFFIX = "(?:Ft|FT|ft|Et|€|£|\\$|₵|₦|[A-Za-z][A-Za-z0-9]{0,2})"

    private val amountAtEnd = Regex(
        "(-)?$WS?($PREFIX)?$WS?($NUMBER)(-)?((?:$WS?$SUFFIX){0,2})$WS*$"
    )
    private val decimalPart = Regex("[.,]($DIGIT{1,2})$")
    private val separator = Regex("[., ]")
    private val anyNumber = Regex("$DIGIT+")
    private val maskChars = setOf('#', '*', 'X', 'x', '•')
    private val spacedMaskChars = setOf('#', '*', '•')
    private val units = setOf("x", "pc", "pcs", "ml", "l", "kg", "g", "cm", "mm", "gr", "cl", "lt")
    private val maxCents = BigInteger.TEN.pow(12)
    private val integerSplit = Regex("[.,](?=$DIGIT{1,2}$)")

    private const val UDIGIT = "\\p{Nd}"
    private const val USPACE = "[\\t\\n\\u000B\\f\\r\\u001C-\\u001F\\u0085\\p{Z}]"
    private val dollarAsS = Regex("(?<![A-Za-z0-9])[Ss](?=$UDIGIT)")
    private val oAfterDigit = Regex("(?<=$UDIGIT)[oO](?=[$UDIGIT .,]|$)")
    private val oAfterSymbol = Regex("(?<=[$€£])[oO](?=$UDIGIT)")
    private val spaceAsDecimal = Regex("([$€£]$USPACE?$UDIGIT{1,3}) ($UDIGIT{2})($USPACE*)$")

    fun repairOcr(text: String): String {
        var repaired = dollarAsS.replace(text, "\\$")
        repaired = oAfterDigit.replace(repaired, "0")
        repaired = oAfterSymbol.replace(repaired, "0")
        return spaceAsDecimal.replace(repaired) { "${it.groupValues[1]}.${it.groupValues[2]}${it.groupValues[3]}" }
    }

    private val isoCodes = listOf(
        "EUR", "USD", "GBP", "GHS", "NGN", "KES", "ZAR", "CHF", "CAD", "AUD", "JPY", "CNY", "INR",
        "SEK", "NOK", "DKK", "PLN", "CZK", "HUF", "XOF", "XAF", "EGP", "MAD", "AED", "IDR", "MYR",
        "SGD", "THB", "PHP", "VND", "RON", "TRY",
    )
    private val isoPattern = Regex("(?<![A-Z])(" + isoCodes.joinToString("|") + ")(?![A-Z])")
    private const val WORD_END = "(?![\\p{L}\\p{N}_])"
    private val marks = listOf(
        Regex("$DIGIT\\s?(Ft|FT|Et)$WORD_END") to "HUF",
        Regex("GH₵|GH¢|₵|(?<![A-Za-z])GHC(?![A-Za-z])") to "GHS",
        Regex("(?<![A-Za-z])Rp\\.?\\s?$DIGIT", RegexOption.IGNORE_CASE) to "IDR",
        Regex("€") to "EUR",
        Regex("£") to "GBP",
        Regex("₦") to "NGN",
        Regex("$DIGIT\\s?(Kč|Kc)$WORD_END") to "CZK",
        Regex("$DIGIT\\s?zł") to "PLN",
    )

    fun find(raw: String): Amount? {
        val text = repairOcr(raw)
        val match = amountAtEnd.find(text) ?: return null
        val suffix = match.groupValues[5].trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (suffix.isNotEmpty() && suffix.first().lowercase() in units) return null
        val numberStart = match.groups[3]!!.range.first
        if (numberStart > 0 && text[numberStart - 1] in maskChars) return null
        val before = text.substring(0, numberStart).trimEnd()
        if (before.length >= 2 && before[before.length - 1] in spacedMaskChars && before[before.length - 2] in spacedMaskChars) {
            return null
        }
        if (match.groupValues[1].isNotEmpty() && match.range.first > 0 && text[match.range.first - 1].isDigit()) return null
        val number = match.groupValues[3]
        val integerPart = integerSplit.split(number).first()
        if (integerPart.startsWith("0") && integerPart.count { it in '0'..'9' } >= 2) return null
        val decimal = decimalPart.find(number)
        val cents: BigInteger
        val decimals: Int
        val grouped: Boolean
        if (decimal != null) {
            val head = number.substring(0, decimal.range.first)
            val whole = head.filter { it in '0'..'9' }.ifEmpty { "0" }
            val digits = decimal.groupValues[1]
            cents = BigInteger(whole) * HUNDRED + BigInteger(digits.padEnd(2, '0'))
            decimals = digits.length
            grouped = separator.containsMatchIn(head)
        } else {
            cents = BigInteger(number.filter { it in '0'..'9' }) * HUNDRED
            decimals = 0
            grouped = separator.containsMatchIn(number)
        }
        if (cents > maxCents) return null
        val negative = match.groupValues[1].isNotEmpty() || match.groupValues[4].isNotEmpty()
        return Amount(
            cents = if (negative) cents.negate() else cents,
            start = match.range.first,
            decimals = decimals,
            grouped = grouped,
            hasSuffix = suffix.isNotEmpty(),
            hasPrefix = match.groupValues[2].isNotEmpty(),
        )
    }

    fun countNumbers(text: String): Int = anyNumber.findAll(text).count()

    fun detectCurrency(text: String): String? {
        isoPattern.find(text.uppercase())?.let { return it.value }
        return marks.firstOrNull { (pattern, _) -> pattern.containsMatchIn(text) }?.second
    }

    private val HUNDRED = BigInteger.valueOf(100)
}
