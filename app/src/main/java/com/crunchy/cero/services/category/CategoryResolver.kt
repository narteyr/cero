package com.crunchy.cero.services.category

import com.crunchy.cero.data.local.dao.DescriptionCategory
import com.crunchy.cero.data.local.dao.ExpenseDao
import com.crunchy.cero.ui.category.ExpenseCategory
import com.crunchy.cero.ui.category.KeywordClassifier
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

fun interface CategoryMemory {
    suspend fun recent(groupId: String): List<DescriptionCategory>
}

class RoomCategoryMemory @Inject constructor(private val expenseDao: ExpenseDao) : CategoryMemory {
    override suspend fun recent(groupId: String): List<DescriptionCategory> = expenseDao.categorizedDescriptions(groupId)
}

class CategoryResolver(
    private val memory: CategoryMemory,
    private val semantic: SemanticCategorizer,
) {

    private val semanticCache = ConcurrentHashMap<String, ExpenseCategory>()

    fun stored(category: String?): ExpenseCategory? = ExpenseCategory.fromStored(category)

    suspend fun suggest(groupId: String?, description: String): ExpenseCategory {
        val key = KeywordClassifier.normalize(description)
        if (key.isEmpty() && description.isBlank()) return ExpenseCategory.General
        if (groupId != null) remembered(groupId, key)?.let { return it }
        val keyword = KeywordClassifier.match(description)
        if (keyword.isConfident) return keyword.category
        semanticCache[key]?.let { return it }
        val meaning = semantic.classify(description)
        val result = meaning ?: keyword.category
        if (meaning != null) semanticCache[key] = result
        return result
    }

    private suspend fun remembered(groupId: String, key: String): ExpenseCategory? {
        if (key.isEmpty()) return null
        return memory.recent(groupId)
            .firstOrNull { KeywordClassifier.normalize(it.description) == key }
            ?.let { ExpenseCategory.fromStored(it.category) }
    }
}
