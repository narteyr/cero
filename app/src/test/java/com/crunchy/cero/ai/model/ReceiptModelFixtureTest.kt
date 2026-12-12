package com.crunchy.cero.ai.model

import com.crunchy.cero.ai.Corner
import com.crunchy.cero.ai.RawLine
import com.crunchy.cero.ai.ScannedItem
import com.crunchy.cero.ai.ScannedReceipt
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class ReceiptModelFixtureTest {

    private val model: ReceiptModel by lazy {
        val dir = File("src/main/assets/receipt_model")
        ReceiptModel.load(File(dir, "trees.json").readText(), File(dir, "metadata.json").readText())
    }

    private val fixtures: List<Pair<String, JsonObject>> by lazy {
        val dir = File(javaClass.classLoader!!.getResource("receipt_fixtures")!!.toURI())
        dir.listFiles()!!.filter { it.extension == "json" }.sortedBy { it.name }
            .map { it.nameWithoutExtension to Json.parseToJsonElement(it.readText()).jsonObject }
    }

    private fun rawLines(fixture: JsonObject): List<RawLine> =
        fixture.getValue("input").jsonObject.getValue("lines").jsonArray.map { line ->
            val obj = line.jsonObject
            RawLine(
                obj.getValue("text").jsonPrimitive.content,
                obj.getValue("corners").jsonArray.map { c ->
                    val (x, y) = c.jsonArray.map { it.jsonPrimitive.double }
                    Corner(x, y)
                },
            )
        }

    private fun hint(fixture: JsonObject): String? =
        fixture.getValue("input").jsonObject["currency_hint"]?.takeIf { it != JsonNull }?.jsonPrimitive?.content

    private fun forEachFixture(check: (String, JsonObject) -> Unit) {
        val failures = fixtures.mapNotNull { (name, fixture) ->
            runCatching { check(name, fixture) }.exceptionOrNull()?.let { "$name: ${it.message}" }
        }
        assertTrue("${failures.size} of ${fixtures.size} fixtures failed:\n" + failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun allFixturesAreLoaded() {
        assertEquals(25, fixtures.size)
    }

    @Test
    fun readingOrderAndRowsMatchPython() = forEachFixture { _, fixture ->
        val prep = model.prepare(rawLines(fixture))
        assertEquals("reading order", fixture.getValue("reading_order").jsonArray.map { it.jsonPrimitive.int }, prep.sourceIndex)
        assertEquals("rows", fixture.getValue("rows").jsonArray.map { row -> row.jsonArray.map { it.jsonPrimitive.int } }, prep.rows)
    }

    @Test
    fun featuresMatchPython() = forEachFixture { _, fixture ->
        val names = fixture.getValue("feature_names").jsonArray.map { it.jsonPrimitive.content }
        val expected = fixture.getValue("features").jsonArray.map { row -> row.jsonArray.map { it.jsonPrimitive.double } }
        val actual = model.featurize(model.prepare(rawLines(fixture)))
        assertEquals("line count", expected.size, actual.size)
        expected.forEachIndexed { line, values ->
            values.forEachIndexed { k, value ->
                if (abs(value - actual[line][k]) > 1e-9) {
                    throw AssertionError("line $line feature ${names[k]}: expected $value, got ${actual[line][k]}")
                }
            }
        }
    }

    @Test
    fun labelsMatchPython() = forEachFixture { _, fixture ->
        val raw = rawLines(fixture)
        val prep = model.prepare(raw)
        val predicted = model.label(prep)
        val byInput = arrayOfNulls<String>(raw.size)
        prep.sourceIndex.forEachIndexed { k, source -> byInput[source] = predicted[k] }
        val expected = fixture.getValue("expected_labels").jsonArray.map { if (it == JsonNull) null else it.jsonPrimitive.content }
        assertEquals(expected, byInput.toList())
    }

    @Test
    fun receiptsMatchPython() = forEachFixture { _, fixture ->
        val out = fixture.getValue("expected_output").jsonObject
        val expected = ScannedReceipt(
            merchant = out["merchant"]?.takeIf { it != JsonNull }?.jsonPrimitive?.content,
            items = out.getValue("items").jsonArray.map {
                val item = it.jsonObject
                ScannedItem(item.getValue("name").jsonPrimitive.content, item.getValue("amount_cents").jsonPrimitive.long)
            },
            subtotalCents = out["subtotal_cents"]?.jsonPrimitive?.longOrNull,
            extrasCents = out.getValue("extras_cents").jsonPrimitive.long,
            totalCents = out.getValue("total_cents").jsonPrimitive.long,
            currency = out["currency"]?.takeIf { it != JsonNull }?.jsonPrimitive?.content,
        )
        assertEquals(expected, model.read(rawLines(fixture), hint(fixture)).receipt)
    }
}
