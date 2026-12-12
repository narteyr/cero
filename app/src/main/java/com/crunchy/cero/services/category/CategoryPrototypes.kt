package com.crunchy.cero.services.category

import com.crunchy.cero.ui.category.ExpenseCategory

object CategoryPrototypes {
    val phrases: Map<ExpenseCategory, List<String>> = mapOf(
        ExpenseCategory.Food to listOf(
            "dinner at a restaurant",
            "lunch with friends",
            "coffee and pastries",
            "pizza delivery",
            "drinks at the bar",
            "takeaway food",
            "sushi",
            "burgers and fries",
        ),
        ExpenseCategory.Groceries to listOf(
            "groceries",
            "supermarket shop",
            "fruit and vegetables",
            "apples and bananas",
            "milk bread and eggs",
            "food shopping at the store",
        ),
        ExpenseCategory.Travel to listOf(
            "flight tickets",
            "hotel booking",
            "holiday trip abroad",
            "airbnb for the weekend",
            "vacation accommodation",
        ),
        ExpenseCategory.Transport to listOf(
            "taxi ride",
            "uber home",
            "bus and metro tickets",
            "train fare",
            "fuel for the car",
            "parking fee",
        ),
        ExpenseCategory.Home to listOf(
            "furniture for the apartment",
            "cleaning supplies",
            "household items",
            "kitchen utensils",
            "repairs around the house",
            "sofa",
            "lamp and decorations",
        ),
        ExpenseCategory.Bills to listOf(
            "monthly rent",
            "electricity bill",
            "internet and wifi",
            "phone bill",
            "streaming subscription",
            "utilities",
        ),
        ExpenseCategory.Fun to listOf(
            "movie tickets",
            "concert",
            "party",
            "museum entry",
            "bowling night",
            "festival passes",
            "games night",
            "night out with friends",
        ),
        ExpenseCategory.Shopping to listOf(
            "new clothes",
            "shoes",
            "birthday present",
            "books",
            "electronics and gadgets",
            "online order",
        ),
    )
}
