package com.crunchy.cero.ai.model

import com.crunchy.cero.ai.ScannedItem
import com.crunchy.cero.ai.ScannedReceipt

object ReceiptAssembler {

    private const val NAME_LOOKBACK_ROWS = 3
    private val extraLabels = setOf("TAX", "SERVICE_TIP", "DISCOUNT")
    private const val LONG_BITS = 62

    fun assemble(prep: PreparedReceipt, labels: List<String>, currencyHint: String?): ScannedReceipt {
        val lines = prep.lines
        val amounts = lines.map { line ->
            Amounts.find(line.text)?.takeIf { it.cents.bitLength() <= LONG_BITS }
        }
        fun cents(i: Int): Long = amounts[i]!!.cents.toLong()

        val merchant = lines.indices.firstOrNull { labels[it] == "MERCHANT" }?.let { cleanName(lines[it].text) }

        val items = mutableListOf<ScannedItem>()
        val pending = mutableListOf<MutableList<Int>>()
        val negativePrices = mutableListOf<Long>()
        prep.rows.forEachIndexed { r, row ->
            for (i in row) {
                val amount = amounts[i]
                when (labels[i]) {
                    "ITEM" -> when {
                        amount != null && amount.cents.signum() > 0 ->
                            items += ScannedItem(cleanName(lines[i].text.substring(0, amount.start)), cents(i))
                        amount != null && amount.cents.signum() < 0 -> negativePrices += cents(i)
                        else -> pending += mutableListOf(i)
                    }
                    "ITEM_NAME" -> {
                        val last = pending.lastOrNull()
                        if (last != null && last.last() == i - 1 && prep.rowOf[i - 1] == r) last += i else pending += mutableListOf(i)
                    }
                    "ITEM_PRICE" -> if (amount != null) {
                        val value = cents(i)
                        if (value < 0) {
                            negativePrices += value
                        } else if (value > 0) {
                            val sameRow = pending.filter { prep.rowOf[it.first()] == r && lines[it.first()].left < lines[i].left }
                            val recent = pending.filter { r - prep.rowOf[it.last()] <= NAME_LOOKBACK_ROWS }
                            val group = sameRow.lastOrNull() ?: recent.lastOrNull()
                            val name = if (group != null) {
                                pending.remove(group)
                                cleanName(group.joinToString(" ") { lines[it].text.trim() })
                            } else {
                                cleanName(lines[i].text.substring(0, amount.start))
                            }
                            items += ScannedItem(name, value)
                        }
                    }
                }
            }
        }

        fun values(label: String): List<Long> = lines.indices.filter { labels[it] == label && amounts[it] != null }.map { cents(it) }

        var total = pickValue(values("TOTAL").filter { it > 0 })
        val subtotal = pickValue(values("SUBTOTAL").filter { it > 0 })
        val tax = values("TAX").sumOf { kotlin.math.abs(it) }
        val service = values("SERVICE_TIP").sumOf { kotlin.math.abs(it) }
        val discounts = -values("DISCOUNT").sumOf { kotlin.math.abs(it) } + negativePrices.sum()
        val components = tax + service + discounts
        val extraLines = lines.indices.count { labels[it] in extraLabels && amounts[it] != null } + negativePrices.size
        val keptItems = dropTotalLookalike(items, total, subtotal, components)
        val itemsSum = keptItems.sumOf { it.amountCents }

        val extras: Long
        if (total == null) {
            total = (subtotal ?: itemsSum) + components
            extras = components
        } else if (itemsSum + components == total) {
            extras = components
        } else if (tax != 0L && itemsSum + components - tax == total) {
            extras = components - tax
        } else if (extraLines >= 2 && kotlin.math.abs(itemsSum + components - total) <= extraLines) {
            extras = total - itemsSum
        } else if (extraLines == 1 && plausibleSingleExtra(total - itemsSum, labels, amounts, total)) {
            extras = total - itemsSum
        } else {
            extras = components
        }

        return ScannedReceipt(
            merchant = merchant,
            items = keptItems,
            subtotalCents = subtotal,
            extrasCents = extras,
            totalCents = total,
            currency = Amounts.detectCurrency(lines.joinToString("\n") { it.text }) ?: currencyHint,
        )
    }

    private fun dropTotalLookalike(items: List<ScannedItem>, total: Long?, subtotal: Long?, components: Long): List<ScannedItem> {
        if (items.size < 2) return items
        val itemsSum = items.sumOf { it.amountCents }
        fun addsUp(value: Long): Boolean =
            value == subtotal || (total != null && (value + components == total || value == total))
        if (addsUp(itemsSum)) return items
        val candidates = setOfNotNull(total, subtotal, subtotal?.plus(components))
        for (index in items.indices.reversed()) {
            val amount = items[index].amountCents
            if (amount in candidates && addsUp(itemsSum - amount)) return items.filterIndexed { i, _ -> i != index }
        }
        return items
    }

    private fun plausibleSingleExtra(implied: Long, labels: List<String>, amounts: List<Amount?>, total: Long): Boolean {
        if (implied == 0L || kotlin.math.abs(implied) * 2 > total) return false
        val isDiscount = labels.indices.any { i ->
            val amount = amounts[i] ?: return@any false
            labels[i] == "DISCOUNT" || (labels[i] in setOf("ITEM", "ITEM_PRICE") && amount.cents.signum() < 0)
        }
        return if (isDiscount) implied < 0 else implied > 0
    }

    private fun pickValue(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val counts = values.groupingBy { it }.eachCount()
        return counts.keys.maxWith(compareBy<Long>({ counts.getValue(it) }, { it }))
    }

    private fun cleanName(text: String): String = text.trim().trimEnd(':', '-', '.', '*').trim()
}
