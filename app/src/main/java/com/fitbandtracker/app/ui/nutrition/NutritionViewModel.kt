package com.fitbandtracker.app.ui.nutrition

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.domain.model.FavoriteMeal
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.FoodProductSearchResult
import com.fitbandtracker.app.domain.model.MacroSummary
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.repository.NutritionRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NutritionUiState(
    val todayDate: String = DateUtils.todayIso(),
    val selectedMealType: MealType = MealType.LUNCH,
    val entries: List<FoodEntry> = emptyList(),
    val favorites: List<FavoriteMeal> = emptyList(),
    val macroSummary: MacroSummary = MacroSummary(),
    val settings: UserSettings = UserSettings(),
    val searchQuery: String = "",
    val searchResults: List<FoodProductSearchResult> = emptyList(),
    val scannedProduct: FoodProductSearchResult? = null,
    val isSearching: Boolean = false,
    val feedbackMessage: String? = null
)

@HiltViewModel
class NutritionViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nutritionRepository: NutritionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val today = DateUtils.todayIso()
    private val selectedMealType = MutableStateFlow(MealType.LUNCH)
    private val searchQuery = MutableStateFlow("")
    private val searchResults = MutableStateFlow<List<FoodProductSearchResult>>(emptyList())
    private val scannedProduct = MutableStateFlow<FoodProductSearchResult?>(null)
    private val isSearching = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    private val dbFlow = combine(
        nutritionRepository.observeFoodEntriesForDate(today),
        nutritionRepository.observeFavoriteMeals(),
        settingsRepository.observeSettings()
    ) { entries, favorites, settings ->
        Triple(entries, favorites, settings)
    }

    private val searchFlow = combine(
        selectedMealType,
        searchQuery,
        searchResults,
        scannedProduct,
        isSearching
    ) { meal, query, results, scanned, loading ->
        SearchState(meal, query, results, scanned, loading)
    }

    val uiState: StateFlow<NutritionUiState> = combine(
        dbFlow,
        searchFlow,
        feedbackMessage
    ) { (entries, favorites, settings), search, feedback ->
        val summary = MacroSummary(
            calories = entries.sumOf { it.calories },
            proteinGrams = entries.sumOf { it.proteinGrams },
            carbsGrams = entries.sumOf { it.carbsGrams },
            fatGrams = entries.sumOf { it.fatGrams }
        )
        NutritionUiState(
            todayDate = today,
            selectedMealType = search.mealType,
            entries = entries,
            favorites = favorites,
            macroSummary = summary,
            settings = settings,
            searchQuery = search.query,
            searchResults = search.results,
            scannedProduct = search.scanned,
            isSearching = search.loading,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NutritionUiState()
    )

    fun selectMealType(mealType: MealType) {
        selectedMealType.value = mealType
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun clearScannedProduct() {
        scannedProduct.value = null
    }

    fun searchOpenFoodFacts() {
        val query = searchQuery.value.trim()
        if (query.length < 2) {
            feedbackMessage.value = "Saisissez au moins 2 caractères pour rechercher."
            return
        }
        viewModelScope.launch {
            isSearching.value = true
            feedbackMessage.value = null
            nutritionRepository.searchProducts(query)
                .onSuccess { results ->
                    searchResults.value = results
                    if (results.isEmpty()) {
                        feedbackMessage.value = "Aucun produit trouvé sur Open Food Facts."
                    }
                }
                .onFailure { err ->
                    feedbackMessage.value = "Erreur réseau Open Food Facts : ${err.localizedMessage}"
                }
            isSearching.value = false
        }
    }

    fun lookupScannedBarcode(barcode: String) {
        viewModelScope.launch {
            isSearching.value = true
            feedbackMessage.value = "Recherche du code-barres $barcode..."
            nutritionRepository.lookupBarcode(barcode)
                .onSuccess { product ->
                    if (product != null) {
                        scannedProduct.value = product
                        feedbackMessage.value = "Produit trouvé : ${product.name}"
                    } else {
                        feedbackMessage.value = "Produit introuvable pour le code $barcode."
                    }
                }
                .onFailure { err ->
                    feedbackMessage.value = "Erreur lookup code-barres : ${err.localizedMessage}"
                }
            isSearching.value = false
        }
    }

    fun addProductToSelectedMeal(product: FoodProductSearchResult, grams: Double = 100.0) {
        val factor = (grams / 100.0).coerceAtLeast(0.05)
        viewModelScope.launch {
            nutritionRepository.addFoodEntry(
                FoodEntry(
                    date = today,
                    mealType = selectedMealType.value,
                    name = product.name,
                    brand = product.brand,
                    barcode = product.barcode,
                    servingGrams = grams,
                    calories = product.caloriesPer100g * factor,
                    proteinGrams = product.proteinPer100g * factor,
                    carbsGrams = product.carbsPer100g * factor,
                    fatGrams = product.fatPer100g * factor
                )
            )
            scannedProduct.value = null
            feedbackMessage.value = "${product.name} ajouté (${selectedMealType.value.displayName})"
            refreshWidgets()
        }
    }

    fun addManualFood(
        name: String,
        mealType: MealType,
        servingGrams: Double,
        calories: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        saveAsFavorite: Boolean
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            nutritionRepository.addFoodEntry(
                FoodEntry(
                    date = today,
                    mealType = mealType,
                    name = name.trim(),
                    servingGrams = servingGrams,
                    calories = calories,
                    proteinGrams = protein,
                    carbsGrams = carbs,
                    fatGrams = fat
                )
            )
            if (saveAsFavorite) {
                nutritionRepository.saveFavoriteMeal(
                    FavoriteMeal(
                        name = name.trim(),
                        defaultMealType = mealType,
                        calories = calories,
                        proteinGrams = protein,
                        carbsGrams = carbs,
                        fatGrams = fat,
                        servingGrams = servingGrams
                    )
                )
            }
            feedbackMessage.value = "$name ajouté au journal"
            refreshWidgets()
        }
    }

    fun logFavorite(favorite: FavoriteMeal) {
        viewModelScope.launch {
            nutritionRepository.addFoodEntry(
                FoodEntry(
                    date = today,
                    mealType = selectedMealType.value,
                    name = favorite.name,
                    servingGrams = favorite.servingGrams,
                    calories = favorite.calories,
                    proteinGrams = favorite.proteinGrams,
                    carbsGrams = favorite.carbsGrams,
                    fatGrams = favorite.fatGrams
                )
            )
            feedbackMessage.value = "Favori « ${favorite.name} » ajouté"
            refreshWidgets()
        }
    }

    fun deleteFavorite(id: Long) {
        viewModelScope.launch {
            nutritionRepository.deleteFavoriteMeal(id)
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            nutritionRepository.deleteFoodEntry(id)
            refreshWidgets()
        }
    }

    fun cloneYesterdayMeal(mealType: MealType) {
        viewModelScope.launch {
            val yesterday = DateUtils.yesterdayIso(today)
            val count = nutritionRepository.cloneMealFromYesterday(yesterday, today, mealType)
            feedbackMessage.value = if (count > 0) {
                "$count aliment(s) cloné(s) depuis hier (${mealType.displayName})"
            } else {
                "Aucun aliment trouvé hier pour ${mealType.displayName}"
            }
            refreshWidgets()
        }
    }

    private suspend fun refreshWidgets() {
        runCatching { FitBandGlanceWidget().updateAll(context) }
    }

    private data class SearchState(
        val mealType: MealType,
        val query: String,
        val results: List<FoodProductSearchResult>,
        val scanned: FoodProductSearchResult?,
        val loading: Boolean
    )
}
