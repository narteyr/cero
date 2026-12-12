package com.crunchy.cero.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptParserTest {

    private fun receipt(vararg rows: String): List<OcrLine> =
        rows.mapIndexed { index, text -> OcrLine(text, 0, index * 40, 600, index * 40 + 30) }

    @Test
    fun usReceiptWithTaxAndTip() {
        val result = ReceiptParser.parse(
            receipt(
                "JOE'S DINER",
                "123 Main St",
                "Burger 12.50",
                "2 x Fries 7.00",
                "Coke 2.50",
                "Subtotal 22.00",
                "Tax 1.98",
                "Tip 4.00",
                "TOTAL 27.98",
                "VISA 27.98",
            )
        )
        assertEquals("JOE'S DINER", result.merchant)
        assertEquals(listOf("Burger" to 1250L, "2 x Fries" to 700L, "Coke" to 250L), result.items.map { it.name to it.amountCents })
        assertEquals(2200L, result.subtotalCents)
        assertEquals(598L, result.extrasCents)
        assertEquals(2798L, result.totalCents)
        assertNull(result.currency)
    }

    @Test
    fun europeanCommaDecimalsAndEuro() {
        val result = ReceiptParser.parse(
            receipt(
                "Cervejaria Ramiro",
                "Gambas al ajillo 18,50 €",
                "Vinho verde 1.234,00 €",
                "IVA 23% 4,10",
                "TOTAL EUR 1.256,60",
            )
        )
        assertEquals(listOf(1850L, 123400L), result.items.map { it.amountCents })
        assertEquals(410L, result.extrasCents)
        assertEquals(125660L, result.totalCents)
        assertEquals("EUR", result.currency)
    }

    @Test
    fun nameAndPriceReadAsSeparateBlocks() {
        val lines = listOf(
            OcrLine("Pad thai", 20, 100, 200, 130),
            OcrLine("14.00", 480, 104, 560, 128),
            OcrLine("Spring rolls", 20, 150, 230, 180),
            OcrLine("6.50", 490, 152, 560, 178),
            OcrLine("Total", 20, 220, 120, 250),
            OcrLine("20.50", 480, 222, 560, 248),
        )
        val result = ReceiptParser.parse(lines)
        assertEquals(listOf("Pad thai" to 1400L, "Spring rolls" to 650L), result.items.map { it.name to it.amountCents })
        assertEquals(2050L, result.totalCents)
    }

    @Test
    fun paymentAndJunkLinesAreSkipped() {
        val result = ReceiptParser.parse(
            receipt(
                "Corner Shop",
                "Date 12.05.2026 14:32",
                "Bread 3.20",
                "Milk 1.80",
                "Total 5.00",
                "Cash 10.00",
                "Change 5.00",
                "Card **** 1234",
            )
        )
        assertEquals(listOf("Bread", "Milk"), result.items.map { it.name })
        assertEquals(500L, result.totalCents)
        assertEquals(0L, result.extrasCents)
    }

    @Test
    fun missingTotalFallsBackToItemsPlusExtras() {
        val result = ReceiptParser.parse(receipt("Cafe", "Latte 4.50", "Croissant 3.00", "Service 0.75"))
        assertEquals(825L, result.totalCents)
        assertEquals(75L, result.extrasCents)
    }

    @Test
    fun discountsReduceExtras() {
        val result = ReceiptParser.parse(receipt("Shop", "Shirt 20.00", "Promo -5.00", "Total 15.00"))
        assertEquals(listOf(2000L), result.items.map { it.amountCents })
        assertEquals(-500L, result.extrasCents)
        assertEquals(1500L, result.totalCents)
    }

    @Test
    fun cediReceipt() {
        val result = ReceiptParser.parse(receipt("Accra Mall", "Jollof GH₵ 45.00", "Total GH₵ 45.00"))
        assertEquals("GHS", result.currency)
        assertEquals(listOf(4500L), result.items.map { it.amountCents })
    }

    @Test
    fun hungarianForintReceiptWithoutDecimals() {
        val result = ReceiptParser.parse(
            receipt(
                "ROSSMANN 202.",
                "1137 BUDAPEST SZENT ISTVAN KORUT 4",
                "NYUGTA",
                "L0 100 ML",
                "3 699 C00",
                "ÖSSZESEN:",
                "3 144 Ft",
                "BANKKARTYA:",
                "3 144 Ft",
                "26/12/09 19:38 2222",
                "ÖSSZEG/AMOUNT 3 144 Ft",
            )
        )
        assertEquals(listOf("L0 100 ML" to 369_900L), result.items.map { it.name to it.amountCents })
        assertEquals(314_400L, result.totalCents)
        assertEquals("HUF", result.currency)
    }

    @Test
    fun garbledTotalWordsAreStillTotals() {
        val result = ReceiptParser.parse(
            receipt(
                "SS/ESEN: 3 144 Ft",
                "BFKKERTYAS 3 144 Et",
                "ROSSMEINN 202.",
                "ENG. SZ./AUTH 042832",
                "ELADRS SAE",
                "SSZEGAMOUN 3 144 Ft",
            )
        )
        assertEquals(emptyList<ScannedItem>(), result.items)
        assertEquals(314_400L, result.totalCents)
        assertEquals("HUF", result.currency)
    }

    @Test
    fun repeatedAmountBecomesTheTotal() {
        val result = ReceiptParser.parse(receipt("Kiosk", "Chips 4.00", "Juice 6.00", "TOT4L-X 10.00", "Paym3nt 10.00"))
        assertEquals(listOf("Chips", "Juice"), result.items.map { it.name })
        assertEquals(1000L, result.totalCents)
    }

    @Test
    fun fuzzyMatchingLeavesNormalItemsAlone() {
        val result = ReceiptParser.parse(receipt("Shop", "Hotel soap 3.00", "Tote bag 5.00", "Chocolate 2.00", "Total 10.00"))
        assertEquals(listOf("Hotel soap", "Tote bag", "Chocolate"), result.items.map { it.name })
        assertEquals(1000L, result.totalCents)
    }

    @Test
    fun plainNumbersWithoutCurrencyAreNotPrices() {
        val result = ReceiptParser.parse(receipt("Shop", "Main street 4", "Water 100 ML", "Bread 2.50", "Total 2.50"))
        assertEquals(listOf("Bread"), result.items.map { it.name })
    }
}
