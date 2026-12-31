package com.fitbandtracker.app.ui.nutrition

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.FoodProductSearchResult
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.domain.usecase.FormatUtils
import com.fitbandtracker.app.ui.components.EmptyStateCard
import com.fitbandtracker.app.ui.components.MacroProgressBar
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.PurpleMacro
import com.fitbandtracker.app.ui.theme.SkySecondary
import kotlinx.coroutines.launch

@Composable
fun NutritionScreen(
    scannedBarcode: String?,
    onBarcodeConsumed: () -> Unit,
    onOpenScanner: () -> Unit,
    viewModel: NutritionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showManualDialog by remember { mutableStateOf(false) }
    var productToPortion by remember { mutableStateOf<FoodProductSearchResult?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(scannedBarcode) {
        if (!scannedBarcode.isNullOrBlank()) {
            viewModel.lookupScannedBarcode(scannedBarcode)
            onBarcodeConsumed()
        }
    }

    LaunchedEffect(state.scannedProduct) {
        state.scannedProduct?.let { productToPortion = it }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Fixed Top Header + Thin Macros Bar + Meal Selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Nutrition",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${FormatUtils.formatInt(state.macroSummary.calories.toInt())} kcal aujourd'hui",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(onClick = onOpenScanner) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scanner")
                        }
                        Button(onClick = { showManualDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manuel")
                        }
                    }
                }

                // Compact fixed 3-column macro bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MacroProgressBar(
                        label = "Protéines",
                        currentGrams = state.macroSummary.proteinGrams,
                        targetGrams = state.settings.proteinTargetGrams,
                        color = EmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    MacroProgressBar(
                        label = "Glucides",
                        currentGrams = state.macroSummary.carbsGrams,
                        targetGrams = state.settings.carbsTargetGrams,
                        color = SkySecondary,
                        modifier = Modifier.weight(1f)
                    )
                    MacroProgressBar(
                        label = "Lipides",
                        currentGrams = state.macroSummary.fatGrams,
                        targetGrams = state.settings.fatTargetGrams,
                        color = AmberAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealType.entries.forEach { meal ->
                        FilterChip(
                            selected = state.selectedMealType == meal,
                            onClick = { viewModel.selectMealType(meal) },
                            label = { Text(meal.displayName) }
                        )
                    }
                }

                state.feedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Journal") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Recherche & Recettes") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Favoris") })
            }

            when (selectedTab) {
                0 -> NutritionJournalTab(
                    state = state,
                    onCloneYesterday = { viewModel.cloneYesterdayMeal(state.selectedMealType) },
                    onDeleteEntryWithUndo = { entry ->
                        viewModel.deleteEntry(entry.id)
                        scope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "« ${entry.name} » supprimé",
                                actionLabel = "Annuler",
                                duration = SnackbarDuration.Short
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                viewModel.restoreEntry(entry)
                            }
                        }
                    },
                    onGoToSearch = { selectedTab = 1 }
                )

                1 -> NutritionSearchAndRecipesTab(
                    state = state,
                    onQueryChange = { viewModel.updateSearchQuery(it) },
                    onSearchSubmit = { viewModel.searchOpenFoodFacts() },
                    onOpenScanner = onOpenScanner,
                    onSelectProduct = { productToPortion = it },
                    onQuickLogRecipe = { viewModel.logRecipeTemplate(it) },
                    onSaveFavorite = { viewModel.saveProductAsFavorite(it) }
                )

                2 -> NutritionFavoritesTab(
                    state = state,
                    onLogFavorite = { viewModel.logFavorite(it) },
                    onDeleteFavorite = { viewModel.deleteFavorite(it) }
                )
            }
        }
    }

    // Portion Dialog with Quick Preset Chips including "1 portion"
    productToPortion?.let { product ->
        var gramsText by remember(product) { mutableStateOf("100") }
        var saveAsFav by remember(product) { mutableStateOf(false) }
        val grams = gramsText.toDoubleOrNull() ?: 100.0
        val factor = (grams / 100.0).coerceAtLeast(0.05)

        AlertDialog(
            onDismissRequest = {
                productToPortion = null
                viewModel.clearScannedProduct()
            },
            title = { Text(product.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (product.brand.isNotBlank()) {
                        Text(product.brand, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("50g" to "50", "100g" to "100", "150g" to "150", "200g" to "200", "1 portion" to "250").forEach { (label, valStr) ->
                            FilterChip(
                                selected = gramsText == valStr,
                                onClick = { gramsText = valStr },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text("Portion exacte (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MacroPillRow(
                        calories = (product.caloriesPer100g * factor).toInt(),
                        protein = (product.proteinPer100g * factor).toInt(),
                        carbs = (product.carbsPer100g * factor).toInt(),
                        fat = (product.fatPer100g * factor).toInt()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveAsFav, onCheckedChange = { saveAsFav = it })
                        Text("Enregistrer aussi dans mes favoris", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addProductToSelectedMeal(product, grams, saveAsFavorite = saveAsFav)
                    productToPortion = null
                }) {
                    Text("Ajouter")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    productToPortion = null
                    viewModel.clearScannedProduct()
                }) {
                    Text("Annuler")
                }
            }
        )
    }

    // Manual Food Dialog
    if (showManualDialog) {
        var name by remember { mutableStateOf("") }
        var grams by remember { mutableStateOf("100") }
        var kcal by remember { mutableStateOf("") }
        var protein by remember { mutableStateOf("0") }
        var carbs by remember { mutableStateOf("0") }
        var fat by remember { mutableStateOf("0") }
        var saveFav by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Ajout manuel (${state.selectedMealType.displayName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nom de l'aliment / recette") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = kcal,
                            onValueChange = { kcal = it },
                            label = { Text("Calories") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = grams,
                            onValueChange = { grams = it },
                            label = { Text("Portion (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = protein,
                            onValueChange = { protein = it },
                            label = { Text("Prot (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbs,
                            onValueChange = { carbs = it },
                            label = { Text("Gluc (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fat,
                            onValueChange = { fat = it },
                            label = { Text("Lip (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = saveFav, onCheckedChange = { saveFav = it })
                        Text("Enregistrer dans mes favoris")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addManualFood(
                        name = name,
                        mealType = state.selectedMealType,
                        servingGrams = grams.toDoubleOrNull() ?: 100.0,
                        calories = kcal.toDoubleOrNull() ?: 0.0,
                        protein = protein.toDoubleOrNull() ?: 0.0,
                        carbs = carbs.toDoubleOrNull() ?: 0.0,
                        fat = fat.toDoubleOrNull() ?: 0.0,
                        saveAsFavorite = saveFav
                    )
                    showManualDialog = false
                }) {
                    Text("Ajouter")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) { Text("Annuler") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutritionJournalTab(
    state: NutritionUiState,
    onCloneYesterday: () -> Unit,
    onDeleteEntryWithUndo: (FoodEntry) -> Unit,
    onGoToSearch: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCloneYesterday,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cloner hier")
                }
                Button(
                    onClick = onGoToSearch,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ajouter")
                }
            }
        }

        if (state.entries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Restaurant,
                    title = "Aucun repas enregistré aujourd'hui",
                    subtitle = "Ajoutez votre premier repas via la recherche, le scanner code-barres ou nos recettes fitness en 1 clic.",
                    accentColor = EmeraldPrimary
                )
            }
        } else {
            MealType.entries.forEach { meal ->
                val mealEntries = state.entries.filter { it.mealType == meal }
                if (mealEntries.isNotEmpty()) {
                    val mealKcal = mealEntries.sumOf { it.calories }.toInt()
                    item(key = "header_${meal.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(meal.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${FormatUtils.formatInt(mealKcal)} kcal",
                                style = MaterialTheme.typography.labelMedium,
                                color = PurpleMacro,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    items(mealEntries, key = { "entry_${it.id}" }) { entry ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    onDeleteEntryWithUndo(entry)
                                    true
                                } else false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(CoralError.copy(alpha = 0.16f))
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = CoralError)
                                }
                            }
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "${entry.name} (${entry.servingGrams.toInt()}g)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        MacroPillRow(
                                            calories = entry.calories.toInt(),
                                            protein = entry.proteinGrams.toInt(),
                                            carbs = entry.carbsGrams.toInt(),
                                            fat = entry.fatGrams.toInt()
                                        )
                                    }
                                    IconButton(onClick = { onDeleteEntryWithUndo(entry) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionSearchAndRecipesTab(
    state: NutritionUiState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenScanner: () -> Unit,
    onSelectProduct: (FoodProductSearchResult) -> Unit,
    onQuickLogRecipe: (com.fitbandtracker.app.data.local.FitnessRecipeTemplate) -> Unit,
    onSaveFavorite: (FoodProductSearchResult) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Rechercher aliment ou recette…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = {
                    if (state.isSearching) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                },
                trailingIcon = {
                    Row {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                            }
                        }
                        IconButton(onClick = onOpenScanner) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scanner")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Poulet", "Skyr", "Avoine", "Riz", "Saumon", "Œuf", "Whey").forEach { tag ->
                    FilterChip(
                        selected = state.searchQuery.equals(tag, ignoreCase = true),
                        onClick = { onQueryChange(tag) },
                        label = { Text(tag) }
                    )
                }
            }
        }

        if (state.searchQuery.isBlank()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.RestaurantMenu, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recettes Fitness (1 clic)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            items(state.builtInRecipes, key = { "recipe_${it.id}" }) { recipe ->
                val factor = recipe.defaultGrams / 100.0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(recipe.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${recipe.category} • ${recipe.description}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { onQuickLogRecipe(recipe) }) { Text("+ Ajouter") }
                        }
                        MacroPillRow(
                            calories = (recipe.caloriesPer100g * factor).toInt(),
                            protein = (recipe.proteinPer100g * factor).toInt(),
                            carbs = (recipe.carbsPer100g * factor).toInt(),
                            fat = (recipe.fatPer100g * factor).toInt()
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = if (state.searchQuery.isBlank()) "Aliments de base (pour 100g)" else "Résultats (${state.searchResults.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.searchResults, key = { "res_${it.barcode}_${it.name}" }) { product ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(product.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (product.brand.isNotBlank()) {
                            Text(product.brand, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        MacroPillRow(
                            calories = product.caloriesPer100g.toInt(),
                            protein = product.proteinPer100g.toInt(),
                            carbs = product.carbsPer100g.toInt(),
                            fat = product.fatPer100g.toInt(),
                            suffix = "/100g"
                        )
                    }
                    Row {
                        IconButton(onClick = { onSaveFavorite(product) }) {
                            Icon(Icons.Rounded.StarBorder, contentDescription = "Favori", tint = AmberAccent)
                        }
                        IconButton(onClick = { onSelectProduct(product) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = EmeraldPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionFavoritesTab(
    state: NutritionUiState,
    onLogFavorite: (com.fitbandtracker.app.domain.model.FavoriteMeal) -> Unit,
    onDeleteFavorite: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.favorites.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Star,
                    title = "Aucun repas favori",
                    subtitle = "Appuyez sur l'étoile ★ d'un aliment ou d'une recette pour l'ajouter ici en 1 tap.",
                    accentColor = AmberAccent
                )
            }
        } else {
            items(state.favorites, key = { "fav_${it.id}" }) { fav ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${fav.name} (${fav.servingGrams.toInt()}g)", fontWeight = FontWeight.SemiBold)
                                MacroPillRow(
                                    calories = fav.calories.toInt(),
                                    protein = fav.proteinGrams.toInt(),
                                    carbs = fav.carbsGrams.toInt(),
                                    fat = fav.fatGrams.toInt()
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { onLogFavorite(fav) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = EmeraldPrimary)
                            }
                            IconButton(onClick = { onDeleteFavorite(fav.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Supprimer")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroPillRow(
    calories: Int,
    protein: Int,
    carbs: Int,
    fat: Int,
    suffix: String = ""
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        MacroChip("${FormatUtils.formatInt(calories)} kcal$suffix", PurpleMacro)
        MacroChip("P ${protein}g", EmeraldPrimary)
        MacroChip("G ${carbs}g", SkySecondary)
        MacroChip("L ${fat}g", AmberAccent)
    }
}

@Composable
private fun MacroChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
