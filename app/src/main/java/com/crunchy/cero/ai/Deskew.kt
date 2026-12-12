package com.crunchy.cero.ai

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class Corner(val x: Double, val y: Double)

data class RawLine(val text: String, val corners: List<Corner>)

object Deskew {

    fun straighten(lines: List<RawLine>): List<OcrLine> {
        val usable = lines.filter { it.corners.size == 4 && it.text.isNotBlank() }
        if (usable.isEmpty()) return emptyList()
        val angle = usable.map(::angleOf).sorted().let { it[it.size / 2] }
        val cosA = cos(-angle)
        val sinA = sin(-angle)
        return usable.map { line ->
            val (p0, p1, _, p3) = line.corners
            val centerX = line.corners.map { it.x }.preciseSum() / 4
            val centerY = line.corners.map { it.y }.preciseSum() / 4
            val width = hypot(p1.x - p0.x, p1.y - p0.y)
            val height = hypot(p3.x - p0.x, p3.y - p0.y)
            val x = centerX * cosA - centerY * sinA
            val y = centerX * sinA + centerY * cosA
            OcrLine(
                text = line.text,
                left = (x - width / 2).roundToInt(),
                top = (y - height / 2).roundToInt(),
                right = (x + width / 2).roundToInt(),
                bottom = (y + height / 2).roundToInt(),
            )
        }
    }

    private fun angleOf(line: RawLine): Double {
        val (p0, p1) = line.corners
        return atan2(p1.y - p0.y, p1.x - p0.x)
    }
}
