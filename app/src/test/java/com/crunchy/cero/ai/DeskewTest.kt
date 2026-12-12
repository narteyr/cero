package com.crunchy.cero.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class DeskewTest {

    private val tilt = Math.toRadians(6.0)

    private fun tilted(text: String, left: Int, top: Int, right: Int, bottom: Int): RawLine {
        fun rotate(x: Int, y: Int) = Corner(
            x * cos(tilt) - y * sin(tilt),
            x * sin(tilt) + y * cos(tilt),
        )
        return RawLine(text, listOf(rotate(left, top), rotate(right, top), rotate(right, bottom), rotate(left, bottom)))
    }

    private val receipt = listOf(
        tilted("Pad thai", 20, 100, 200, 130),
        tilted("14.00", 480, 100, 560, 130),
        tilted("Spring rolls", 20, 150, 230, 180),
        tilted("6.50", 490, 150, 560, 180),
        tilted("Total", 20, 220, 120, 250),
        tilted("20.50", 480, 220, 560, 250),
    )

    @Test
    fun straightenedLinesGroupIntoTheRightRows() {
        val rows = ReceiptParser.groupRows(Deskew.straighten(receipt))
        assertEquals(listOf("Pad thai 14.00", "Spring rolls 6.50", "Total 20.50"), rows)
    }

    @Test
    fun withoutStraighteningTheRowsBreak() {
        val boxes = receipt.map { line ->
            OcrLine(
                line.text,
                line.corners.minOf { it.x }.toInt(),
                line.corners.minOf { it.y }.toInt(),
                line.corners.maxOf { it.x }.toInt(),
                line.corners.maxOf { it.y }.toInt(),
            )
        }
        assertNotEquals(listOf("Pad thai 14.00", "Spring rolls 6.50", "Total 20.50"), ReceiptParser.groupRows(boxes))
    }

    @Test
    fun tiltedReceiptParsesCorrectly() {
        val result = ReceiptParser.parse(Deskew.straighten(receipt))
        assertEquals(listOf("Pad thai" to 1400L, "Spring rolls" to 650L), result.items.map { it.name to it.amountCents })
        assertEquals(2050L, result.totalCents)
    }

    @Test
    fun levelReceiptIsUnchanged() {
        val level = listOf(RawLine("Tea 2.00", listOf(Corner(0.0, 0.0), Corner(100.0, 0.0), Corner(100.0, 20.0), Corner(0.0, 20.0))))
        assertEquals(listOf(OcrLine("Tea 2.00", 0, 0, 100, 20)), Deskew.straighten(level))
    }
}
