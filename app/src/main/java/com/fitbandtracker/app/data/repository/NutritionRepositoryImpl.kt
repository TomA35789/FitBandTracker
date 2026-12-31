package com.fitbandtracker.app.data.repository

import com.fitbandtracker.app.data.local.BuiltInFrenchFoodCatalog
import com.fitbandtracker.app.data.local.dao.FoodDao
import com.fitbandtracker.app.data.local.entity.FavoriteMealEntity
import com.fitbandtracker.app.data.local.entity.FoodEntryEntity
import com.fitbandtracker.app.data.remote.OpenFoodFactsApi
import com.fitbandtracker.app.data.remote.dto.OffProductDto
import com.fitbandtracker.app.domain.model.FavoriteMeal
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.FoodProductSearchResult
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.domain.repository.NutritionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NutritionRepositoryImpl @Inject constructor(
    private val foodDao: FoodDao,
    private val api: OpenFoodFactsApi
) : NutritionRepository {

    override fun observeFoodEntriesForDate(date: String): Flow<List<FoodEntry>> =
        foodDao.observeForDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeFoodEntriesInRange(startDate: String, endDate: String): Flow<List<FoodEntry>> =
        foodDao.observeInRange(startDate, endDate).map { list -> list.map { it.toDomain() } }

    override suspend fun getFoodEntriesForDate(date: String): List<FoodEntry> =
        foodDao.getForDate(date).map { it.toDomain() }

    override suspend fun getFoodEntriesInRange(startDate: String, endDate: String): List<FoodEntry> =
        foodDao.getInRange(startDate, endDate).map { it.toDomain() }

    override suspend fun addFoodEntry(entry: FoodEntry): Long =
        foodDao.insertEntry(entry.toEntity())

    override suspend fun deleteFoodEntry(id: Long) =
        foodDao.deleteEntry(id)

    override suspend fun cloneMealFromYesterday(
        yesterdayDate: String,
        todayDate: String,
        mealType: MealType
    ): Int {
        val yesterdayEntries = foodDao.getForDateAndMeal(yesterdayDate, mealType.name)
        if (yesterdayEntries.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val cloned = yesterdayEntries.map {
            it.copy(id = 0L, date = todayDate, timestampMillis = now)
        }
        foodDao.insertEntries(cloned)
        return cloned.size
    }

    override fun observeFavoriteMeals(): Flow<List<FavoriteMeal>> =
        foodDao.observeFavorites().map { list -> list.map { it.toDomain() } }

    override suspend fun saveFavoriteMeal(favorite: FavoriteMeal): Long =
        foodDao.insertFavorite(favorite.toEntity())

    override suspend fun deleteFavoriteMeal(id: Long) =
        foodDao.deleteFavorite(id)

    override suspend fun searchProducts(query: String): Result<List<FoodProductSearchResult>> {
        val localMatches = BuiltInFrenchFoodCatalog.searchLocal(query)
        val remoteResult = runCatching {
            val response = api.searchProducts(query = query.trim())
            response.products
                .mapNotNull { it.toSearchResult() }
                .sortedByDescending { it.caloriesPer100g > 0.0 }
                .distinctBy { "${it.name.lowercase()}_${it.brand.lowercase()}" }
        }
        return remoteResult.fold(
            onSuccess = { remote ->
                Result.success((localMatches + remote).distinctBy { it.barcode.ifBlank { it.name.lowercase() } })
            },
            onFailure = { error ->
                if (localMatches.isNotEmpty()) {
                    Result.success(localMatches)
                } else {
                    Result.failure(error)
                }
            }
        )
    }

    override suspend fun lookupBarcode(barcode: String): Result<FoodProductSearchResult?> =
        runCatching {
            val response = api.getProductByBarcode(barcode.trim())
            if (response.status == 1) response.product?.toSearchResult(barcode) else null
        }

    private fun OffProductDto.toSearchResult(fallbackCode: String = ""): FoodProductSearchResult? {
        val resolvedName = productNameFr?.takeIf { it.isNotBlank() }
            ?: productName?.takeIf { it.isNotBlank() }
            ?: return null

        val kcalFromKj = nutriments?.energyKj100g?.let { it / 4.184 }
        val kcal = (nutriments?.energyKcal100g
            ?: nutriments?.energyKcalFallback
            ?: kcalFromKj
            ?: 0.0).coerceAtLeast(0.0)

        return FoodProductSearchResult(
            barcode = code?.takeIf { it.isNotBlank() } ?: fallbackCode,
            name = resolvedName.trim(),
            brand = brands?.trim().orEmpty(),
            caloriesPer100g = kcal,
            proteinPer100g = (nutriments?.proteins100g ?: 0.0).coerceAtLeast(0.0),
            carbsPer100g = (nutriments?.carbohydrates100g ?: 0.0).coerceAtLeast(0.0),
            fatPer100g = (nutriments?.fat100g ?: 0.0).coerceAtLeast(0.0)
        )
    }

    private fun FoodEntryEntity.toDomain() = FoodEntry(
        id = id,
        date = date,
        mealType = runCatching { MealType.valueOf(mealType) }.getOrDefault(MealType.SNACK),
        name = name,
        brand = brand,
        barcode = barcode,
        servingGrams = servingGrams,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        timestampMillis = timestampMillis
    )

    private fun FoodEntry.toEntity() = FoodEntryEntity(
        id = id,
        date = date,
        mealType = mealType.name,
        name = name,
        brand = brand,
        barcode = barcode,
        servingGrams = servingGrams,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        timestampMillis = timestampMillis
    )

    private fun FavoriteMealEntity.toDomain() = FavoriteMeal(
        id = id,
        name = name,
        defaultMealType = runCatching { MealType.valueOf(defaultMealType) }.getOrDefault(MealType.LUNCH),
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        servingGrams = servingGrams
    )

    private fun FavoriteMeal.toEntity() = FavoriteMealEntity(
        id = id,
        name = name,
        defaultMealType = defaultMealType.name,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        servingGrams = servingGrams
    )
}
