package com.crunchy.cero.ai.model

import com.crunchy.cero.ai.Deskew
import com.crunchy.cero.ai.OcrLine
import com.crunchy.cero.ai.RawLine
import java.math.BigInteger
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

class PreparedReceipt(
    val lines: List<OcrLine>,
    val sourceIndex: List<Int>,
    val rowOf: List<Int>,
    val rows: List<List<Int>>,
)

class LineFeatures(private val keywords: Keywords) {

    private val groups = keywords.groupNames

    private val baseNames = listOf(
        "x_left", "x_right", "x_center", "y_center", "width", "height_rel", "row_pos", "rows_from_bottom",
        "first_in_row", "last_in_row", "n_in_row",
        "n_chars", "letter_frac", "digit_frac", "upper_frac", "n_tokens", "has_colon", "ends_colon", "starts_dash",
        "has_percent", "qty_like", "date_like", "time_like", "long_digits", "has_stars", "n_numbers",
        "has_amount", "amount_only", "letters_before_amount", "log_amount", "negative", "decimals", "grouped",
        "has_suffix", "has_prefix", "amount_rel_max", "is_max_amount", "amount_repeats", "amount_rank",
        "amount_eq_next_amount", "amount_eq_sum_above",
    ) + groups.map { "kw_$it" }

    private val rowNames = listOf("row_mate_amount_right", "row_mate_letters_left", "row_mate_amount_value_rel") +
        groups.map { "row_kw_$it" } +
        listOf("total_kw_above", "amount_lines_above_frac", "amount_lines_below_frac")

    private val neighbourKeys = listOf(
        "has_amount", "amount_only", "x_center", "x_right", "letter_frac", "is_max_amount", "amount_repeats",
        "date_like", "qty_like", "amount_rel_max", "ends_colon",
    ) + groups.map { "kw_$it" }

    private val neighbourNames = NEIGHBOUR_OFFSETS.flatMap { o -> neighbourKeys.map { "${offsetName(o)}_$it" } } +
        NEIGHBOUR_OFFSETS.map { "${offsetName(it)}_dy" } +
        NEIGHBOUR_OFFSETS.map { "${offsetName(it)}_exists" }

    val featureNames: List<String> = baseNames + rowNames + neighbourNames

    fun prepare(rawLines: List<RawLine>): PreparedReceipt {
        val usable = rawLines.indices.filter { rawLines[it].corners.size == 4 && rawLines[it].text.isNotBlank() }
        val straight = Deskew.straighten(usable.map { rawLines[it] })
        val order = straight.indices.sortedBy { straight[it].top + straight[it].bottom }
        val rows = mutableListOf<MutableList<Int>>()
        for (k in order) {
            val last = rows.lastOrNull()
            if (last != null && last.any { overlapsVertically(straight[it], straight[k]) }) last += k else rows += mutableListOf(k)
        }
        val sortedRows = rows.map { row -> row.sortedBy { straight[it].left } }
        val reading = sortedRows.flatten()
        val position = reading.withIndex().associate { (n, k) -> k to n }
        val newRows = sortedRows.map { row -> row.map { position.getValue(it) } }
        val rowOf = IntArray(reading.size)
        newRows.forEachIndexed { r, row -> row.forEach { rowOf[it] = r } }
        return PreparedReceipt(
            lines = reading.map { straight[it] },
            sourceIndex = reading.map { usable[it] },
            rowOf = rowOf.toList(),
            rows = newRows,
        )
    }

    fun featurize(prep: PreparedReceipt): List<DoubleArray> {
        val base = baseFeatures(prep)
        val lines = prep.lines
        val n = lines.size
        val amountLines = (0 until n).filter { base[it].getValue("has_amount") != 0.0 }
        return (0 until n).map { i ->
            val f = HashMap(base[i])
            val mates = prep.rows[prep.rowOf[i]].filter { it != i }
            val rightMates = mates.filter { lines[it].left >= lines[i].left }
            val leftMates = mates.filter { lines[it].left < lines[i].left }
            f["row_mate_amount_right"] = flag(rightMates.any { base[it].getValue("has_amount") != 0.0 })
            f["row_mate_letters_left"] = flag(leftMates.any { base[it].getValue("letter_frac") > 0.3 })
            val mateAmounts = mates.filter { base[it].getValue("has_amount") != 0.0 }.map { base[it].getValue("amount_rel_max") }
            f["row_mate_amount_value_rel"] = mateAmounts.maxOrNull() ?: MISSING
            for (g in groups) {
                f["row_kw_$g"] = mates.maxOfOrNull { base[it].getValue("kw_$g") } ?: 0.0
            }
            f["total_kw_above"] = (0 until i).filter { prep.rowOf[it] < prep.rowOf[i] }
                .maxOfOrNull { base[it].getValue("kw_total") } ?: 0.0
            val amountCount = max(amountLines.size, 1).toDouble()
            f["amount_lines_above_frac"] = amountLines.count { it < i } / amountCount
            f["amount_lines_below_frac"] = amountLines.count { it > i } / amountCount
            for (o in NEIGHBOUR_OFFSETS) {
                val j = i + o
                val name = offsetName(o)
                if (j in 0 until n) {
                    for (k in neighbourKeys) f["${name}_$k"] = base[j].getValue(k)
                    f["${name}_dy"] = base[j].getValue("y_center") - base[i].getValue("y_center")
                    f["${name}_exists"] = 1.0
                } else {
                    for (k in neighbourKeys) f["${name}_$k"] = MISSING
                    f["${name}_dy"] = 0.0
                    f["${name}_exists"] = 0.0
                }
            }
            DoubleArray(featureNames.size) { f.getValue(featureNames[it]) }
        }
    }

    private fun baseFeatures(prep: PreparedReceipt): List<Map<String, Double>> {
        val lines = prep.lines
        if (lines.isEmpty()) return emptyList()
        val left = lines.minOf { it.left }
        val right = lines.maxOf { it.right }
        val top = lines.minOf { it.top }
        val bottom = lines.maxOf { it.bottom }
        val width = max(right - left, 1).toDouble()
        val height = max(bottom - top, 1).toDouble()
        val medianHeight = max(lines.map { it.height }.sorted()[lines.size / 2], 1).toDouble()
        val nRows = prep.rows.size
        val amounts = lines.map { Amounts.find(it.text) }
        val positives = amounts.mapNotNull { it?.cents }.filter { it.signum() > 0 }
        val maxAmount = positives.maxOrNull() ?: BigInteger.ZERO
        val distinctDesc = positives.distinct().sortedDescending()

        return lines.mapIndexed { i, line ->
            val text = line.text.trim()
            val letters = text.filter { it.isLetter() }
            val digits = text.count { it.isDigit() }
            val row = prep.rows[prep.rowOf[i]]
            val amount = amounts[i]
            val f = HashMap<String, Double>()
            f["x_left"] = (line.left - left) / width
            f["x_right"] = (line.right - left) / width
            f["x_center"] = ((line.left + line.right) / 2.0 - left) / width
            f["y_center"] = ((line.top + line.bottom) / 2.0 - top) / height
            f["width"] = (line.right - line.left) / width
            f["height_rel"] = line.height / medianHeight
            f["row_pos"] = prep.rowOf[i].toDouble() / max(nRows - 1, 1)
            f["rows_from_bottom"] = min(nRows - 1 - prep.rowOf[i], 10).toDouble()
            f["first_in_row"] = flag(row.first() == i)
            f["last_in_row"] = flag(row.last() == i)
            f["n_in_row"] = row.size.toDouble()
            f["n_chars"] = text.length.toDouble()
            f["letter_frac"] = letters.length.toDouble() / max(text.length, 1)
            f["digit_frac"] = digits.toDouble() / max(text.length, 1)
            f["upper_frac"] = letters.count { it.isUpperCase() }.toDouble() / max(letters.length, 1)
            f["n_tokens"] = countTokens(text).toDouble()
            f["has_colon"] = flag(':' in text)
            f["ends_colon"] = flag(text.endsWith(":"))
            f["starts_dash"] = flag(text.startsWith("-"))
            f["has_percent"] = flag('%' in text)
            f["qty_like"] = flag(qtyLike.containsMatchIn(text))
            f["date_like"] = flag(dateLike.containsMatchIn(text))
            f["time_like"] = flag(timeLike.containsMatchIn(text))
            f["long_digits"] = flag(longDigits.containsMatchIn(text))
            f["has_stars"] = flag('*' in text)
            f["n_numbers"] = Amounts.countNumbers(text).toDouble()
            if (amount != null) {
                val abs = amount.cents.abs()
                val before = line.text.substring(0, amount.start)
                f["has_amount"] = 1.0
                f["amount_only"] = flag(before.none { it.isLetter() })
                f["letters_before_amount"] = before.count { it.isLetter() }.toDouble()
                f["log_amount"] = log10((abs + BigInteger.ONE).toDouble())
                f["negative"] = flag(amount.cents.signum() < 0)
                f["decimals"] = amount.decimals.toDouble()
                f["grouped"] = flag(amount.grouped)
                f["has_suffix"] = flag(amount.hasSuffix)
                f["has_prefix"] = flag(amount.hasPrefix)
                f["amount_rel_max"] = if (maxAmount.signum() != 0) ratio(abs, maxAmount) else 0.0
                f["is_max_amount"] = flag(amount.cents == maxAmount && maxAmount.signum() > 0)
                f["amount_repeats"] = amounts.count { it != null && it.cents.abs() == abs }.toDouble()
                val rank = distinctDesc.indexOf(abs).takeIf { it >= 0 } ?: distinctDesc.size
                f["amount_rank"] = rank.toDouble() / max(distinctDesc.size, 1)
                val next = amounts.subList(i + 1, amounts.size).firstOrNull { it != null }
                f["amount_eq_next_amount"] = flag(next != null && next.cents.abs() == abs)
                val above = amounts.subList(0, i).mapNotNull { it?.cents }.filter { it.signum() > 0 }
                f["amount_eq_sum_above"] = flag(above.isNotEmpty() && abs.signum() > 0 && sumsToAbove(above, abs))
            } else {
                for (k in ZERO_WITHOUT_AMOUNT) f[k] = 0.0
                for (k in MISSING_WITHOUT_AMOUNT) f[k] = MISSING
            }
            keywords.scores(text).forEach { (g, score) -> f["kw_$g"] = score }
            f
        }
    }

    private fun sumsToAbove(above: List<BigInteger>, target: BigInteger): Boolean {
        var suffix = BigInteger.ZERO
        for (j in above.indices.reversed()) {
            suffix += above[j]
            if (j < above.size - 1 && suffix == target) return true
        }
        return false
    }

    private fun ratio(a: BigInteger, b: BigInteger): Double =
        if (a.bitLength() < 53 && b.bitLength() < 53) a.toDouble() / b.toDouble()
        else a.toBigDecimal().divide(b.toBigDecimal(), java.math.MathContext.DECIMAL64).toDouble()

    private fun overlapsVertically(a: OcrLine, b: OcrLine): Boolean {
        val overlap = min(a.bottom, b.bottom) - max(a.top, b.top)
        val smaller = min(a.height, b.height)
        return smaller > 0 && overlap * 2 >= smaller
    }

    private fun countTokens(text: String): Int {
        var count = 0
        var inToken = false
        for (c in text) {
            if (c.isWhitespace()) {
                inToken = false
            } else if (!inToken) {
                inToken = true
                count++
            }
        }
        return count
    }

    private fun flag(value: Boolean): Double = if (value) 1.0 else 0.0

    companion object {
        const val MISSING = -1.0
        private val NEIGHBOUR_OFFSETS = listOf(-2, -1, 1, 2)
        private val ZERO_WITHOUT_AMOUNT = listOf(
            "has_amount", "amount_only", "letters_before_amount", "negative", "decimals", "grouped",
            "has_suffix", "has_prefix", "is_max_amount", "amount_eq_next_amount", "amount_eq_sum_above",
        )
        private val MISSING_WITHOUT_AMOUNT = listOf("log_amount", "amount_rel_max", "amount_repeats", "amount_rank")
        private val dateLike = Regex("[0-9]{1,4}[/.\\-][0-9]{1,2}[/.\\-][0-9]{1,4}")
        private val timeLike = Regex("[0-9]{1,2}:[0-9]{2}")
        private val qtyLike = Regex("(^|\\s)[0-9]+(?:[.,][0-9]+)?\\s*[xX×@]|[xX×@]\\s*[0-9]|^\\s*[0-9]+\\s*$")
        private val longDigits = Regex("[0-9]{6,}")

        private fun offsetName(offset: Int): String = if (offset < 0) "n$offset" else "n+$offset"
    }
}
