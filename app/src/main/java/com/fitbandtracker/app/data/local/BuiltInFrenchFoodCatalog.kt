package com.fitbandtracker.app.data.local

import com.fitbandtracker.app.domain.model.FoodProductSearchResult

data class FitnessRecipeTemplate(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val defaultGrams: Double,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double
) {
    fun toSearchResult() = FoodProductSearchResult(
        barcode = "recipe_$id",
        name = name,
        brand = "Recette • $category",
        caloriesPer100g = caloriesPer100g,
        proteinPer100g = proteinPer100g,
        carbsPer100g = carbsPer100g,
        fatPer100g = fatPer100g
    )
}

/**
 * Instant offline French fitness recipes & staple foods so nutrition search is always fast,
 * accurate, and user-friendly even if Open Food Facts is slow or offline.
 */
object BuiltInFrenchFoodCatalog {

    val recipes: List<FitnessRecipeTemplate> = listOf(
        FitnessRecipeTemplate(
            id = "porridge_whey",
            name = "Porridge Avoine, Whey & Banane",
            category = "Petit-déjeuner",
            description = "60g flocons d'avoine, 30g whey, 1 banane, lait d'amande",
            defaultGrams = 300.0,
            caloriesPer100g = 152.0,
            proteinPer100g = 11.5,
            carbsPer100g = 21.0,
            fatPer100g = 2.4
        ),
        FitnessRecipeTemplate(
            id = "omelette_prot",
            name = "Omelette Protéinée (3 œufs + dinde)",
            category = "Petit-déjeuner",
            description = "3 œufs entiers, 60g blanc de dinde, épinards, herbes",
            defaultGrams = 240.0,
            caloriesPer100g = 138.0,
            proteinPer100g = 14.5,
            carbsPer100g = 1.2,
            fatPer100g = 8.2
        ),
        FitnessRecipeTemplate(
            id = "bowl_poulet_riz",
            name = "Bowl Poulet Grillé, Riz Basmati & Avocat",
            category = "Déjeuner",
            description = "150g poulet, 150g riz cuit, 1/2 avocat, brocolis",
            defaultGrams = 400.0,
            caloriesPer100g = 148.0,
            proteinPer100g = 12.2,
            carbsPer100g = 14.5,
            fatPer100g = 4.6
        ),
        FitnessRecipeTemplate(
            id = "pates_saumon",
            name = "Pâtes Complètes au Saumon & Citron",
            category = "Déjeuner",
            description = "160g pâtes complètes cuites, 130g saumon, crème légère",
            defaultGrams = 350.0,
            caloriesPer100g = 165.0,
            proteinPer100g = 11.8,
            carbsPer100g = 16.0,
            fatPer100g = 5.9
        ),
        FitnessRecipeTemplate(
            id = "salade_cesar_fit",
            name = "Salade César Fit au Poulet",
            category = "Dîner",
            description = "Salade romaine, 140g poulet grillé, parmesan, sauce yaourt",
            defaultGrams = 320.0,
            caloriesPer100g = 112.0,
            proteinPer100g = 13.0,
            carbsPer100g = 5.2,
            fatPer100g = 4.1
        ),
        FitnessRecipeTemplate(
            id = "steak_patate_douce",
            name = "Steak Haché 5% & Patate Douce Rôtie",
            category = "Dîner",
            description = "150g bœuf 5% MG, 200g patate douce au four, haricots verts",
            defaultGrams = 420.0,
            caloriesPer100g = 118.0,
            proteinPer100g = 10.5,
            carbsPer100g = 13.2,
            fatPer100g = 2.5
        ),
        FitnessRecipeTemplate(
            id = "wrap_thon",
            name = "Wrap Thon, Fromage Frais & Crudités",
            category = "Déjeuner",
            description = "1 tortilla blé complet, 100g thon naturel, fromage frais, tomate",
            defaultGrams = 250.0,
            caloriesPer100g = 144.0,
            proteinPer100g = 14.0,
            carbsPer100g = 14.2,
            fatPer100g = 3.2
        ),
        FitnessRecipeTemplate(
            id = "skyr_fruits",
            name = "Bowl Skyr, Fruits Rouges & Amandes",
            category = "Collation",
            description = "200g Skyr nature, 60g fruits rouges, 15g amandes, filet miel",
            defaultGrams = 280.0,
            caloriesPer100g = 96.0,
            proteinPer100g = 8.9,
            carbsPer100g = 8.4,
            fatPer100g = 2.9
        ),
        FitnessRecipeTemplate(
            id = "shake_whey",
            name = "Shaker Whey Isolat + Banane",
            category = "Collation",
            description = "30g whey isolat, eau fraîche, 1 banane moyenne",
            defaultGrams = 150.0,
            caloriesPer100g = 142.0,
            proteinPer100g = 17.5,
            carbsPer100g = 16.0,
            fatPer100g = 0.8
        )
    )

    val staples: List<FoodProductSearchResult> = listOf(
        FoodProductSearchResult("staple_poulet", "Blanc de poulet grillé", "Aliment de base", 165.0, 31.0, 0.0, 3.6),
        FoodProductSearchResult("staple_dinde", "Escalope de dinde", "Aliment de base", 135.0, 29.0, 0.0, 1.5),
        FoodProductSearchResult("staple_saumon", "Pavé de saumon", "Aliment de base", 208.0, 20.0, 0.0, 13.0),
        FoodProductSearchResult("staple_thon", "Thon au naturel", "Aliment de base", 116.0, 26.0, 0.0, 1.0),
        FoodProductSearchResult("staple_oeuf", "Œuf entier", "Aliment de base", 143.0, 12.6, 0.7, 9.5),
        FoodProductSearchResult("staple_skyr", "Skyr nature 0%", "Aliment de base", 63.0, 10.5, 4.0, 0.2),
        FoodProductSearchResult("staple_fb", "Fromage blanc 0%", "Aliment de base", 48.0, 8.0, 3.8, 0.1),
        FoodProductSearchResult("staple_riz", "Riz basmati cuit", "Aliment de base", 130.0, 2.7, 28.0, 0.3),
        FoodProductSearchResult("staple_pates", "Pâtes complètes cuites", "Aliment de base", 149.0, 5.5, 29.0, 0.9),
        FoodProductSearchResult("staple_avoine", "Flocons d'avoine", "Aliment de base", 372.0, 13.5, 58.7, 7.0),
        FoodProductSearchResult("staple_patate", "Patate douce cuite", "Aliment de base", 86.0, 1.6, 20.1, 0.1),
        FoodProductSearchResult("staple_banane", "Banane", "Aliment de base", 89.0, 1.1, 22.8, 0.3),
        FoodProductSearchResult("staple_pomme", "Pomme", "Aliment de base", 52.0, 0.3, 13.8, 0.2),
        FoodProductSearchResult("staple_avocat", "Avocat", "Aliment de base", 160.0, 2.0, 8.5, 14.7),
        FoodProductSearchResult("staple_amandes", "Amandes naturelles", "Aliment de base", 579.0, 21.2, 21.6, 49.9),
        FoodProductSearchResult("staple_whey", "Protéine Whey Isolat", "Aliment de base", 370.0, 85.0, 3.0, 1.5),
        FoodProductSearchResult("staple_steak5", "Steak haché 5% MG", "Aliment de base", 125.0, 21.0, 0.0, 4.5),
        FoodProductSearchResult("staple_brocoli", "Brocoli cuit vapeur", "Aliment de base", 35.0, 2.4, 7.2, 0.4)
    )

    fun searchLocal(query: String): List<FoodProductSearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return recipes.map { it.toSearchResult() }
        val matchingRecipes = recipes.filter {
            it.name.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.category.lowercase().contains(q)
        }.map { it.toSearchResult() }
        val matchingStaples = staples.filter {
            it.name.lowercase().contains(q)
        }
        return matchingRecipes + matchingStaples
    }
}
