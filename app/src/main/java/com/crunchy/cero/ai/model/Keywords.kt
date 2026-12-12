package com.crunchy.cero.ai.model

import java.text.Normalizer
import kotlin.math.max

class Keywords(private val groups: Map<String, List<String>>) {

    val groupNames: List<String> = groups.keys.toList()

    private val prepared = groups.mapValues { (_, words) ->
        words.map { word ->
            val target = lettersOnly(word)
            val pattern = if (target.length < SHORT_WORD) {
                Regex("(?:^|[^\\p{L}])" + Regex.escape(word) + "(?:$|[^\\p{L}])")
            } else {
                null
            }
            PreparedWord(target, pattern)
        }
    }

    fun scores(text: String): Map<String, Double> {
        val norm = normalize(text)
        val textLetters = lettersOnly(norm)
        return prepared.mapValues { (_, words) -> words.maxOf { score(norm, textLetters, it) } }
    }

    private fun score(norm: String, textLetters: String, word: PreparedWord): Double {
        word.pattern?.let { return if (it.containsMatchIn(norm)) 1.0 else 0.0 }
        if (textLetters.isEmpty()) return 0.0
        val distance = approximateSubstringDistance(textLetters, word.letters)
        return max(0.0, 1.0 - distance.toDouble() / word.letters.length)
    }

    private class PreparedWord(val letters: String, val pattern: Regex?)

    companion object {
        private const val SHORT_WORD = 4
        private val marks = Regex("\\p{Mn}+")

        fun normalize(text: String): String =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(marks, "")

        fun lettersOnly(text: String): String = text.filter { it.isLetter() }

        fun approximateSubstringDistance(text: String, word: String): Int {
            var previous = IntArray(text.length + 1)
            for (i in 1..word.length) {
                val current = IntArray(text.length + 1)
                current[0] = i
                for (j in 1..text.length) {
                    val cost = if (word[i - 1] == text[j - 1]) 0 else 1
                    current[j] = minOf(previous[j - 1] + cost, previous[j] + 1, current[j - 1] + 1)
                }
                previous = current
            }
            return previous.min()
        }
    }
}
