package com.crunchy.cero.ai.model

import com.crunchy.cero.ai.preciseSum
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.exp

@Serializable
private class TreesFile(
    val format: String,
    @SerialName("num_class") val numClass: Int,
    val trees: List<Tree>,
)

@Serializable
class Tree(
    val feature: IntArray,
    val threshold: DoubleArray,
    val left: IntArray,
    val right: IntArray,
    val leaf: DoubleArray,
) {
    fun value(x: DoubleArray): Double {
        if (feature.isEmpty()) return leaf[0]
        var node = 0
        while (node >= 0) node = if (x[feature[node]] <= threshold[node]) left[node] else right[node]
        return leaf[-node - 1]
    }
}

class TreeEnsemble(val numClass: Int, private val trees: List<Tree>) {

    fun probabilities(x: DoubleArray): DoubleArray {
        val scores = DoubleArray(numClass)
        trees.forEachIndexed { t, tree -> scores[t % numClass] += tree.value(x) }
        val top = scores.max()
        val exps = DoubleArray(numClass) { exp(scores[it] - top) }
        val total = exps.asIterable().preciseSum()
        return DoubleArray(numClass) { exps[it] / total }
    }

    fun predict(x: DoubleArray): Int {
        val probabilities = probabilities(x)
        var best = 0
        for (k in 1 until numClass) if (probabilities[k] > probabilities[best]) best = k
        return best
    }

    companion object {
        private const val FORMAT = "cero-trees-v1"
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(text: String): TreeEnsemble {
            val file = json.decodeFromString<TreesFile>(text)
            require(file.format == FORMAT) { "Unsupported model format ${file.format}" }
            return TreeEnsemble(file.numClass, file.trees)
        }
    }
}
