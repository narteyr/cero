package com.crunchy.cero.services.category

import com.crunchy.cero.data.local.dao.DescriptionCategory
import com.crunchy.cero.ui.category.ExpenseCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryResolverTest {

    private class FakeEngine(private val vectors: Map<String, FloatArray>) : TextEmbeddingEngine {
        var calls = 0
        override suspend fun embed(text: String): FloatArray? {
            calls++
            return vectors[text] ?: floatArrayOf(0f, 0f, 1f)
        }
    }

    private val prototypes = mapOf(
        ExpenseCategory.Groceries to listOf("groceries"),
        ExpenseCategory.Food to listOf("dinner"),
    )

    private val engine = FakeEngine(
        mapOf(
            "groceries" to floatArrayOf(1f, 0f, 0f),
            "dinner" to floatArrayOf(0f, 1f, 0f),
            "apples" to floatArrayOf(0.9f, 0.1f, 0f),
            "Mazel" to floatArrayOf(0.1f, 0.9f, 0f),
        )
    )

    private fun resolver(memory: List<DescriptionCategory> = emptyList()) = CategoryResolver(
        memory = { memory },
        semantic = SemanticCategorizer(engine, prototypes),
    )

    @Test
    fun groupMemoryWinsOverEverything() = runBlocking {
        val memory = listOf(DescriptionCategory("Tesco ", "Fun"))
        assertEquals(ExpenseCategory.Fun, resolver(memory).suggest("g1", "tesco"))
    }

    @Test
    fun confidentKeywordSkipsTheModel() = runBlocking {
        assertEquals(ExpenseCategory.Groceries, resolver().suggest("g1", "Tesco run"))
        assertEquals(0, engine.calls)
    }

    @Test
    fun meaningCoversUnknownWords() = runBlocking {
        assertEquals(ExpenseCategory.Groceries, resolver().suggest("g1", "apples"))
        assertEquals(ExpenseCategory.Food, resolver().suggest(null, "Mazel"))
    }

    @Test
    fun unrelatedTextFallsBackToGeneral() = runBlocking {
        assertEquals(ExpenseCategory.General, resolver().suggest("g1", "stuff for Anna"))
        assertEquals(ExpenseCategory.General, resolver().suggest("g1", "  "))
    }

    @Test
    fun storedValueParses() {
        assertEquals(ExpenseCategory.Bills, resolver().stored("Bills"))
        assertEquals(null, resolver().stored("bogus"))
    }
}
