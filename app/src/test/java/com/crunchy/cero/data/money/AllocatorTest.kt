package com.crunchy.cero.data.money

import org.junit.Assert.assertEquals
import org.junit.Test

class AllocatorTest {

    @Test
    fun equalWeightsSpreadTheExtraCent() {
        val shares = Allocator.byWeight(1000, mapOf("a" to 1L, "b" to 1L, "c" to 1L))
        assertEquals(1000L, shares.values.sum())
        assertEquals(listOf(333L, 333L, 334L), shares.values.sorted())
    }

    @Test
    fun proportionalWeights() {
        val shares = Allocator.byWeight(300, mapOf("a" to 2000L, "b" to 1000L))
        assertEquals(mapOf("a" to 200L, "b" to 100L), shares)
    }

    @Test
    fun negativeTotalForDiscounts() {
        val shares = Allocator.byWeight(-500, mapOf("a" to 1L, "b" to 1L))
        assertEquals(-500L, shares.values.sum())
    }

    @Test
    fun allZeroWeightsSplitEqually() {
        val shares = Allocator.byWeight(100, mapOf("a" to 0L, "b" to 0L))
        assertEquals(mapOf("a" to 50L, "b" to 50L), shares)
    }

    @Test
    fun mergeAddsPerPerson() {
        assertEquals(mapOf("a" to 3L, "b" to 2L), Allocator.merge(mapOf("a" to 1L), mapOf("a" to 2L, "b" to 2L)))
    }
}
