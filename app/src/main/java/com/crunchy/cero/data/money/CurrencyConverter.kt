package com.crunchy.cero.data.money

import java.math.BigDecimal
import java.math.RoundingMode

object CurrencyConverter {

    fun rate(from: String, to: String, perEur: Map<String, Double>): Double? {
        if (from == to) return 1.0
        val fromPerEur = perEur[from] ?: return null
        val toPerEur = perEur[to] ?: return null
        if (fromPerEur <= 0.0) return null
        return toPerEur / fromPerEur
    }

    fun convert(cents: Long, rate: Double): Long =
        BigDecimal.valueOf(cents)
            .multiply(BigDecimal.valueOf(rate))
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()

    fun convertShares(shares: Map<String, Long>, rate: Double, convertedTotal: Long): Map<String, Long> {
        if (shares.isEmpty()) return emptyMap()
        val exact = shares.mapValues { [_, cents] -> BigDecimal.valueOf(cents).multiply(BigDecimal.valueOf(rate)) }
        val floored = exact.mapValues { [_, value] -> value.setScale(0, RoundingMode.FLOOR).toLong() }
        var leftover = convertedTotal - floored.values.sum()
        val byRemainder = exact.entries.sortedByDescending { [id, value] -> value.subtract(BigDecimal.valueOf(floored.getValue(id))) }
        val result = floored.toMutableMap()
        for ([id, _] in byRemainder) {
            if (leftover <= 0) break
            result[id] = result.getValue(id) + 1
            leftover--
        }
        return result
    }
}
