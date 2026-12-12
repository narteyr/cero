package com.crunchy.cero.ai.model

import com.crunchy.cero.ai.RawLine
import com.crunchy.cero.ai.ScannedReceipt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LabelledLine(val sourceIndex: Int, val text: String, val label: String)

class ModelReading(val receipt: ScannedReceipt, val lines: List<LabelledLine>)

class ReceiptModel(
    private val trees: TreeEnsemble,
    val labels: List<String>,
    private val features: LineFeatures,
) {

    fun prepare(rawLines: List<RawLine>): PreparedReceipt = features.prepare(rawLines)

    fun featurize(prep: PreparedReceipt): List<DoubleArray> = features.featurize(prep)

    fun label(prep: PreparedReceipt): List<String> = featurize(prep).map { labels[trees.predict(it)] }

    fun read(rawLines: List<RawLine>, currencyHint: String? = null): ModelReading {
        val prep = prepare(rawLines)
        val predicted = label(prep)
        return ModelReading(
            receipt = ReceiptAssembler.assemble(prep, predicted, currencyHint),
            lines = prep.lines.mapIndexed { i, line -> LabelledLine(prep.sourceIndex[i], line.text, predicted[i]) },
        )
    }

    companion object {
        fun load(treesJson: String, metadataJson: String): ReceiptModel {
            val metadata = Json.parseToJsonElement(metadataJson).jsonObject
            val labels = metadata.getValue("labels").jsonArray.map { it.jsonPrimitive.content }
            val featureNames = metadata.getValue("feature_names").jsonArray.map { it.jsonPrimitive.content }
            val keywordGroups = metadata.getValue("keywords").jsonObject.mapValues { (_, words) ->
                words.jsonArray.map { it.jsonPrimitive.content }
            }
            val features = LineFeatures(Keywords(keywordGroups))
            require(features.featureNames == featureNames) { "Feature definitions changed since the model was trained" }
            val trees = TreeEnsemble.parse(treesJson)
            require(trees.numClass == labels.size) { "Model has ${trees.numClass} classes, metadata has ${labels.size}" }
            return ReceiptModel(trees, labels, features)
        }
    }
}
