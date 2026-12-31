package com.fitbandtracker.app.ui.nutrition

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.data.local.BuiltInFrenchFoodCatalog
import com.fitbandtracker.app.data.local.FitnessRecipeTemplate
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val builtInRecipes: List<FitnessRecipeTemplate> = BuiltInFrenchFoodCatalog.recipes,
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
    private val searchResults = MutableStateFlow<List<FoodProductSearchResult>>(
        BuiltInFrenchFoodCatalog.staples.take(8)
    )
    private val scannedProduct = MutableStateFlow<FoodProductSearchResult?>(null)
    private val isSearching = MutableStateFlow(false)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    private var searchJob: Job? = null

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
            builtInRecipes = BuiltInFrenchFoodCatalog.recipes,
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
        searchJob?.cancel()

        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            isSearching.value = false
            searchResults.value = BuiltInFrenchFoodCatalog.staples.take(8)
            feedbackMessage.value = null
            return
        }

        // Show instant local French matches right away while waiting for debounce
        val instantLocal = BuiltInFrenchFoodCatalog.searchLocal(trimmed)
        if (instantLocal.isNotEmpty()) {
            searchResults.value = instantLocal
        }

        if (trimmed.length >= 2) {
            searchJob = viewModelScope.launch {
                delay(450L)
                executeRemoteSearch(trimmed)
            }
        }
    }

    fun searchOpenFoodFacts() {
        val query = searchQuery.value.trim()
        if (query.length < 2) {
            feedbackMessage.value = "Saisissez au moins 2 caractères."
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeRemoteSearch(query)
        }
    }

    private suspend fun executeRemoteSearch(query: String) {
        isSearching.value = true
        feedbackMessage.value = null
        nutritionRepository.searchProducts(query)
            .onSuccess { results ->
                searchResults.value = results
                if (results.isEmpty()) {
                    feedbackMessage.value = "Aucun produit trouvé pour « $query »."
                }
            }
            .onFailure {
                val localFallback = BuiltInFrenchFoodCatalog.searchLocal(query)
                searchResults.value = localFallback
                feedbackMessage.value = if (localFallback.isNotEmpty()) {
                    "Open Food Facts lent/indisponible — résultats locaux affichés."
                } else {
                    "Open Food Facts indisponible pour le moment. Réessayez ou utilisez l'ajout manuel."
                }
            }
        isSearching.value = false
    }

    fun clearScannedProduct() {
        scannedProduct.value = null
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
                        feedbackMessage.value = "Code $barcode non référencé sur Open Food Facts."
                    }
                }
                .onFailure {
                    feedbackMessage.value = "Erreur réseau lors de la lecture du code $barcode."
                }
            isSearching.value = false
        }
    }

    fun addProductToSelectedMeal(
        product: FoodProductSearchResult,
        grams: Double = 100.0,
        saveAsFavorite: Boolean = false
    ) {
        val factor = (grams / 100.0).coerceAtLeast(0.05)
        val cal = product.caloriesPer100g * factor
        val prot = product.proteinPer100g * factor
        val carbs = product.carbsPer100g * factor
        val fat = product.fatPer100g * factor

        viewModelScope.launch {
            nutritionRepository.addFoodEntry(
                FoodEntry(
                    date = today,
                    mealType = selectedMealType.value,
                    name = product.name,
                    brand = product.brand,
                    barcode = product.barcode,
                    servingGrams = grams,
                    calories = cal,
                    proteinGrams = prot,
                    carbsGrams = carbs,
                    fatGrams = fat
                )
            )
            if (saveAsFavorite) {
                nutritionRepository.saveFavoriteMeal(
                    FavoriteMeal(
                        name = product.name,
                        defaultMealType = selectedMealType.value,
                        calories = cal,
                        proteinGrams = prot,
                        carbsGrams = carbs,
                        fatGrams = fat,
                        servingGrams = grams
                    )
                )
            }
            scannedProduct.value = null
            feedbackMessage.value = "✓ ${product.name} (${grams.toInt()}g) ajouté à ${selectedMealType.value.displayName}"
            refreshWidgets()
        }
    }

    fun logRecipeTemplate(recipe: FitnessRecipeTemplate) {
        addProductToSelectedMeal(
            product = recipe.toSearchResult(),
            grams = recipe.defaultGrams,
            saveAsFavorite = false
        )
    }

    fun saveProductAsFavorite(product: FoodProductSearchResult, grams: Double = 100.0) {
        val factor = (grams / 100.0).coerceAtLeast(0.05)
        viewModelScope.launch {
            nutritionRepository.saveFavoriteMeal(
                FavoriteMeal(
                    name = product.name,
                    defaultMealType = selectedMealType.value,
                    calories = product.caloriesPer100g * factor,
                    proteinGrams = product.proteinPer100g * factor,
                    carbsGrams = product.carbsPer100g * factor,
                    fatGrams = product.fatPer100g * factor,
                    servingGrams = grams
                )
            )
            feedbackMessage.value = "★ ${product.name} ajouté aux favoris"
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
            feedbackMessage.value = "✓ $name ajouté au journal"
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
            feedbackMessage.value = "✓ Favori « ${favorite.name} » ajouté"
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

    fun restoreEntry(entry: FoodEntry) {
        viewModelScope.launch {
            nutritionRepository.addFoodEntry(entry.copy(id = 0L))
            refreshWidgets()
        }
    }

    fun cloneYesterdayMeal(mealType: MealType) {
        viewModelScope.launch {
            val yesterday = DateUtils.yesterdayIso(today)
            val count = nutritionRepository.cloneMealFromYesterday(yesterday, today, mealType)
            feedbackMessage.value = if (count > 0) {
                "✓ $count aliment(s) cloné(s) depuis hier (${mealType.displayName})"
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
