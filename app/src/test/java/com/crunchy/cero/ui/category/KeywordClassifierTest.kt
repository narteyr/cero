package com.crunchy.cero.ui.category

import org.junit.Assert.assertEquals
import org.junit.Test

class KeywordClassifierTest {

    private fun assertCategory(expected: ExpenseCategory, text: String) =
        assertEquals(text, expected, KeywordClassifier.classify(text))

    @Test
    fun picksObviousCategories() {
        assertCategory(ExpenseCategory.Food, "Dinner at Mazel Tov")
        assertCategory(ExpenseCategory.Groceries, "Tesco run")
        assertCategory(ExpenseCategory.Transport, "Taxi home")
        assertCategory(ExpenseCategory.Travel, "Airbnb Vienna")
        assertCategory(ExpenseCategory.Bills, "Electricity")
        assertCategory(ExpenseCategory.Fun, "Sziget tickets")
        assertCategory(ExpenseCategory.Shopping, "Birthday gift")
        assertCategory(ExpenseCategory.Home, "IKEA lamp")
    }

    @Test
    fun phrasesBeatSingleWords() {
        assertCategory(ExpenseCategory.Bills, "Gas bill")
        assertCategory(ExpenseCategory.Transport, "Gas")
        assertCategory(ExpenseCategory.Groceries, "Food shop")
        assertCategory(ExpenseCategory.Transport, "Train tickets")
    }

    @Test
    fun handlesAccentsPluralsAndEmoji() {
        assertCategory(ExpenseCategory.Food, "Étterem")
        assertCategory(ExpenseCategory.Food, "Pizzas")
        assertCategory(ExpenseCategory.Food, "🍕")
        assertCategory(ExpenseCategory.Bills, "Rezsi")
    }

    @Test
    fun fallsBackToGeneral() {
        assertCategory(ExpenseCategory.General, "")
        assertCategory(ExpenseCategory.General, "Stuff for Anna")
    }
}
