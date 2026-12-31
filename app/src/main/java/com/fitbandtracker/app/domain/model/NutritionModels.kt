package com.fitbandtracker.app.domain.model

enum class MealType(val displayName: String) {
    BREAKFAST("Petit-déjeuner"),
    LUNCH("Déjeuner"),
    DINNER("Dîner"),
    SNACK("Collations")
}

data class FoodEntry(
    val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val mealType: MealType,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val servingGrams: Double = 100.0,
    val calories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class FavoriteMeal(
    val id: Long = 0L,
    val name: String,
    val defaultMealType: MealType,
    val calories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val servingGrams: Double = 100.0
)

data class FoodProductSearchResult(
    val barcode: String,
    val name: String,
    val brand: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double
)

data class MacroSummary(
    val calories: Double = 0.0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0
)
