package com.crunchy.cero.services.category

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.crunchy.cero.ui.category.ExpenseCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SemanticCategorizerTest {

    private val categorizer = SemanticCategorizer(
        MediaPipeTextEmbeddingEngine(InstrumentationRegistry.getInstrumentation().targetContext)
    )

    private val resolver = CategoryResolver(memory = { emptyList() }, semantic = categorizer)

    private val cases = listOf(
        "apples" to ExpenseCategory.Groceries,
        "bananas and yoghurt" to ExpenseCategory.Groceries,
        "Mazel Tov dinner" to ExpenseCategory.Food,
        "sushi night" to ExpenseCategory.Food,
        "Ryanair to Rome" to ExpenseCategory.Travel,
        "hostel in Prague" to ExpenseCategory.Travel,
        "cab to the station" to ExpenseCategory.Transport,
        "Netflix" to ExpenseCategory.Bills,
        "gas and electric" to ExpenseCategory.Bills,
        "new sofa" to ExpenseCategory.Home,
        "escape room" to ExpenseCategory.Fun,
        "sneakers" to ExpenseCategory.Shopping,
        "headphones" to ExpenseCategory.Shopping,
        "pasta and tomatoes" to ExpenseCategory.Groceries,
        "train to Vienna" to ExpenseCategory.Transport,
        "random stuff" to ExpenseCategory.General,
        "for Anna" to ExpenseCategory.General,
    )

    @Test
    fun classifiesByMeaning() = runBlocking {
        val failures = cases.mapNotNull { (text, expected) ->
            val ranked = categorizer.rank(text)
            val actual = resolver.suggest(null, text)
            Log.i("SemanticTest", "$text -> $actual | " + ranked.take(3).joinToString { "${it.category}=%.3f".format(it.similarity) })
            if (actual != expected) "$text: expected $expected, got $actual" else null
        }
        assertEquals(failures.joinToString("\n"), 0, failures.size)
    }
}
