package com.crunchy.cero.ui.category

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.crunchy.cero.R
import com.crunchy.cero.ui.theme.Palette
import java.text.Normalizer

enum class ExpenseCategory(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
    val tint: Color?,
) {
    Food(R.drawable.ic_category_food, R.string.category_food, Palette.Apricot),
    Travel(R.drawable.ic_category_travel, R.string.category_travel, Palette.Lilac),
    Home(R.drawable.ic_category_home, R.string.category_home, Palette.Butter),
    Groceries(R.drawable.ic_category_groceries, R.string.category_groceries, Palette.Mint),
    Transport(R.drawable.ic_category_transport, R.string.category_transport, Palette.Sky),
    Fun(R.drawable.ic_category_fun, R.string.category_fun, Palette.Pink),
    Bills(R.drawable.ic_category_bills, R.string.category_bills, Palette.Apricot),
    Shopping(R.drawable.ic_category_shopping, R.string.category_shopping, Palette.Lilac),
    General(R.drawable.ic_category_general, R.string.category_general, null);

    companion object {
        fun fromStored(name: String?): ExpenseCategory? = entries.firstOrNull { it.name == name }
    }
}

data class KeywordMatch(val category: ExpenseCategory, val score: Int) {
    val isConfident: Boolean get() = score >= KeywordClassifier.CONFIDENT_SCORE
}

object KeywordClassifier {

    private const val PHRASE_WEIGHT = 3
    private const val WORD_WEIGHT = 2
    const val CONFIDENT_SCORE = WORD_WEIGHT
    private const val STEM_WEIGHT = 1

    private class Lexicon(
        val phrases: Set<String> = emptySet(),
        val words: Set<String> = emptySet(),
        val stems: Set<String> = emptySet(),
        val emoji: Set<String> = emptySet(),
    )

    private val lexicons: Map<ExpenseCategory, Lexicon> = mapOf(
        ExpenseCategory.Bills to Lexicon(
            phrases = setOf("gas bill", "electric bill", "water bill", "phone bill", "internet bill", "power bill", "common cost"),
            words = setOf(
                "bill", "bills", "rent", "utilities", "utility", "electricity", "electric", "water", "wifi", "internet",
                "broadband", "phone", "mobile", "insurance", "subscription", "netflix", "spotify", "icloud", "hbo",
                "disney", "youtube", "council", "deposit", "rezsi", "lakber", "alberlet", "villany", "kozos",
            ),
            stems = setOf("subscri", "insur", "utilit", "electr"),
            emoji = setOf("💡", "🧾", "📱", "🔌"),
        ),
        ExpenseCategory.Groceries to Lexicon(
            phrases = setOf("food shop", "food shopping", "weekly shop", "corner shop"),
            words = setOf(
                "grocery", "groceries", "supermarket", "market", "tesco", "spar", "aldi", "lidl", "penny", "auchan",
                "coop", "walmart", "costco", "kroger", "safeway", "trader", "sainsbury", "asda", "waitrose",
                "milk", "bread", "eggs", "veg", "vegetables", "fruit", "produce", "bevasarlas", "abc",
            ),
            stems = setOf("grocer", "supermark", "bevasarl"),
            emoji = setOf("🛒", "🥦", "🥕", "🍎", "🥚", "🥛"),
        ),
        ExpenseCategory.Food to Lexicon(
            phrases = setOf("take away", "takeaway", "eating out", "food delivery", "street food"),
            words = setOf(
                "food", "dinner", "lunch", "breakfast", "brunch", "meal", "restaurant", "cafe", "coffee", "pizza",
                "burger", "sushi", "ramen", "kebab", "gyros", "langos", "tacos", "bakery", "dessert",
                "snacks", "snack", "wolt", "foodpanda", "deliveroo", "doordash", "ubereats", "mcdonalds", "kfc",
                "starbucks", "bistro", "pub", "drinks", "beer", "wine", "cocktails", "bar", "etterem", "ebed",
                "vacsora", "reggeli", "kave", "sor",
            ),
            stems = setOf("restaur", "pizz", "burg", "dinn", "brunch", "breakf", "etter", "cafe"),
            emoji = setOf("🍕", "🍔", "🍣", "🍜", "🌮", "☕", "🍺", "🍷", "🍽", "🥐", "🍝"),
        ),
        ExpenseCategory.Transport to Lexicon(
            phrases = setOf("gas station", "petrol station", "parking ticket", "bus ticket", "train ticket", "metro pass"),
            words = setOf(
                "taxi", "cab", "uber", "lyft", "bolt", "bus", "metro", "tram", "subway", "train", "rail", "fuel",
                "petrol", "diesel", "gas", "parking", "toll", "bike", "scooter", "lime", "car", "rental", "bkk",
                "mav", "volan", "berlet", "jegy", "benzin", "commute", "transit", "ticket",
            ),
            stems = setOf("transp", "commut", "parki"),
            emoji = setOf("🚕", "🚗", "🚌", "🚇", "🚆", "⛽", "🚲", "🛴"),
        ),
        ExpenseCategory.Travel to Lexicon(
            phrases = setOf("road trip", "plane ticket", "boarding pass", "city break"),
            words = setOf(
                "trip", "travel", "flight", "flights", "plane", "airport", "airbnb", "hotel", "hostel", "booking",
                "ryanair", "wizz", "wizzair", "easyjet", "lufthansa", "vacation", "holiday", "visa", "luggage",
                "tour", "cruise", "camping", "utazas", "szallas", "repulo",
            ),
            stems = setOf("vacat", "holid", "hotel", "hostel", "flight", "utaz", "szall"),
            emoji = setOf("✈", "🏨", "🧳", "🏖", "🗺", "🏕"),
        ),
        ExpenseCategory.Home to Lexicon(
            phrases = setOf("cleaning supplies", "toilet paper", "house stuff", "flat stuff"),
            words = setOf(
                "home", "house", "flat", "apartment", "furniture", "ikea", "cleaning", "cleaner", "detergent",
                "repair", "plumber", "decor", "kitchen", "bathroom", "towels", "bedding", "lamp", "plants",
                "household", "lakas", "takaritas",
            ),
            stems = setOf("furnit", "househ", "clean", "repai", "takarit"),
            emoji = setOf("🏠", "🛋", "🧹", "🧽", "🪴"),
        ),
        ExpenseCategory.Fun to Lexicon(
            phrases = setOf("night out", "escape room", "board game"),
            words = setOf(
                "movie", "movies", "cinema", "film", "concert", "tickets", "festival", "party", "club", "bowling",
                "karaoke", "museum", "theatre", "theater", "show", "game", "games", "gig", "sziget", "spa",
                "bath", "baths", "furdo", "szechenyi", "gellert", "mozi", "buli",
            ),
            stems = setOf("concer", "festiv", "cinem", "karao", "museu", "theat"),
            emoji = setOf("🎬", "🎟", "🎉", "🎮", "🎳", "🎤", "🎶", "🎭"),
        ),
        ExpenseCategory.Shopping to Lexicon(
            words = setOf(
                "shopping", "clothes", "clothing", "shoes", "jacket", "amazon", "zara", "uniqlo", "primark",
                "gift", "gifts", "present", "books", "book", "electronics", "headphones", "charger", "mall",
                "pharmacy", "makeup", "dm", "rossmann", "ajandek", "ruha", "konyv",
            ),
            stems = setOf("cloth", "shopp", "electron", "pharma"),
            emoji = setOf("🛍", "👕", "👟", "🎁", "📚"),
        ),
    )

    private val priority = listOf(
        ExpenseCategory.Bills,
        ExpenseCategory.Groceries,
        ExpenseCategory.Transport,
        ExpenseCategory.Travel,
        ExpenseCategory.Food,
        ExpenseCategory.Home,
        ExpenseCategory.Fun,
        ExpenseCategory.Shopping,
    )

    fun classify(text: String): ExpenseCategory = match(text).category

    fun match(text: String): KeywordMatch {
        if (text.isBlank()) return KeywordMatch(ExpenseCategory.General, 0)
        val normalized = normalize(text)
        val tokens = normalized.split(' ').filter { it.isNotEmpty() }
        val padded = " ${tokens.joinToString(" ")} "
        var best = ExpenseCategory.General
        var bestScore = 0
        for (category in priority) {
            val lexicon = lexicons.getValue(category)
            var score = 0
            lexicon.phrases.forEach { if (padded.contains(" ${normalize(it)} ")) score += PHRASE_WEIGHT }
            lexicon.emoji.forEach { if (text.contains(it)) score += PHRASE_WEIGHT }
            tokens.forEach { token ->
                when {
                    token in lexicon.words || singular(token) in lexicon.words -> score += WORD_WEIGHT
                    token.length >= 4 && lexicon.stems.any { token.startsWith(normalize(it)) } -> score += STEM_WEIGHT
                }
            }
            if (score > bestScore) {
                best = category
                bestScore = score
            }
        }
        return KeywordMatch(best, bestScore)
    }

    private fun singular(token: String): String = if (token.length > 3 && token.endsWith('s')) token.dropLast(1) else token

    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
}
