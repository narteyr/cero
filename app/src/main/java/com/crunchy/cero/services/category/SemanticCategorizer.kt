package com.crunchy.cero.services.category

import com.crunchy.cero.ui.category.ExpenseCategory
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.sqrt

data class SemanticScore(val category: ExpenseCategory, val similarity: Float)

class SemanticCategorizer(
    private val engine: TextEmbeddingEngine,
    private val prototypes: Map<ExpenseCategory, List<String>> = CategoryPrototypes.phrases,
    private val minSimilarity: Float = MIN_SIMILARITY,
    private val minMargin: Float = MIN_MARGIN,
) {

    private val mutex = Mutex()
    private var vectors: Map<ExpenseCategory, List<FloatArray>>? = null
    private var center: FloatArray? = null

    suspend fun classify(text: String): ExpenseCategory? {
        val ranked = rank(text)
        val best = ranked.firstOrNull() ?: return null
        val runnerUp = ranked.getOrNull(1)?.similarity ?: -1f
        return best.category.takeIf { best.similarity >= minSimilarity && best.similarity - runnerUp >= minMargin }
    }

    suspend fun rank(text: String): List<SemanticScore> {
        val raw = engine.embed(text) ?: return emptyList()
        val known = prototypeVectors() ?: return emptyList()
        val query = minus(raw, center)
        return known
            .map { (category, examples) -> SemanticScore(category, examples.maxOf { cosine(query, it) }) }
            .sortedByDescending { it.similarity }
    }

    private suspend fun prototypeVectors(): Map<ExpenseCategory, List<FloatArray>>? = mutex.withLock {
        vectors ?: run {
            val built = prototypes.mapValues { (_, phrases) -> phrases.mapNotNull { engine.embed(it) } }
            if (built.values.any { it.isEmpty() }) return@withLock null
            val mean = mean(built.values.flatten())
            center = mean
            built.mapValues { (_, examples) -> examples.map { minus(it, mean) } }.also { vectors = it }
        }
    }

    private fun mean(all: List<FloatArray>): FloatArray {
        val out = FloatArray(all.first().size)
        all.forEach { v -> for (i in out.indices) out[i] += v[i] }
        for (i in out.indices) out[i] /= all.size
        return out
    }

    private fun minus(a: FloatArray, b: FloatArray?): FloatArray =
        if (b == null) a else FloatArray(a.size) { a[it] - b[it] }

    private fun cosine(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        return if (normA == 0f || normB == 0f) 0f else dot / (sqrt(normA) * sqrt(normB))
    }

    companion object {
        const val MIN_SIMILARITY = 0.35f
        const val MIN_MARGIN = 0.03f
    }
}
