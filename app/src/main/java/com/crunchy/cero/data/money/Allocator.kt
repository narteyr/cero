package com.crunchy.cero.data.money

object Allocator {

    fun byWeight(totalCents: Long, weights: Map<String, Long>): Map<String, Long> {
        if (weights.isEmpty()) return emptyMap()
        if (totalCents < 0) return byWeight(-totalCents, weights).mapValues { (_, cents) -> -cents }
        val positive = weights.mapValues { (_, weight) -> weight.coerceAtLeast(0L) }
        val effective = if (positive.values.sum() == 0L) weights.mapValues { 1L } else positive
        val weightSum = effective.values.sum()
        val result = effective.mapValues { (_, weight) -> totalCents * weight / weightSum }.toMutableMap()
        var leftover = totalCents - result.values.sum()
        val byRemainder = effective.entries.sortedByDescending { (_, weight) -> totalCents * weight % weightSum }
        for ((id, _) in byRemainder) {
            if (leftover <= 0) break
            result[id] = result.getValue(id) + 1
            leftover--
        }
        return result
    }

    fun merge(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> =
        (a.keys + b.keys).associateWith { (a[it] ?: 0L) + (b[it] ?: 0L) }
}
