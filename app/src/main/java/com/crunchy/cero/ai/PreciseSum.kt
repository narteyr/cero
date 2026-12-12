package com.crunchy.cero.ai

import kotlin.math.abs

fun Iterable<Double>.preciseSum(): Double {
    var sum = 0.0
    var compensation = 0.0
    for (x in this) {
        val t = sum + x
        compensation += if (abs(sum) >= abs(x)) (sum - t) + x else (x - t) + sum
        sum = t
    }
    return if (compensation != 0.0 && compensation.isFinite()) sum + compensation else sum
}
