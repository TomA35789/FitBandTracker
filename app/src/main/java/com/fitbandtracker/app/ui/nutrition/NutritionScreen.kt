package com.fitbandtracker.app.ui.nutrition

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.domain.model.FoodProductSearchResult
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.ui.components.MacroProgressBar
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.PurpleMacro
import com.fitbandtracker.app.ui.theme.SkySecondary

@Composable
fun NutritionScreen(
    scannedBarcode: String?,
    onBarcodeConsumed: () -> Unit,
    onOpenScanner: () -> Unit,
    viewModel: NutritionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showManualDialog by remember { mutableStateOf(false) }
    var productToPortion by remember { mutableStateOf<FoodProductSearchResult?>(null) }

    LaunchedEffect(scannedBarcode) {
        if (!scannedBarcode.isNullOrBlank()) {
            viewModel.lookupScannedBarcode(scannedBarcode)
            onBarcodeConsumed()
        }
    }

    LaunchedEffect(state.scannedProduct) {
        state.scannedProduct?.let { productToPortion = it }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Quick Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Journal Alimentaire",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${state.macroSummary.calories.toInt()} kcal consommées aujourd'hui",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenScanner) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scanner", modifier = Modifier.size(18.dp))
                    }
                    Button(onClick = { showManualDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Ajouter", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Manuel")
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Macros Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Macronutriments du jour",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    MacroProgressBar(
                        label = "Protéines",
                        currentGrams = state.macroSummary.proteinGrams,
                        targetGrams = state.settings.proteinTargetGrams,
                        color = EmeraldPrimary
                    )
                    MacroProgressBar(
                        label = "Glucides",
                        currentGrams = state.macroSummary.carbsGrams,
                        targetGrams = state.settings.carbsTargetGrams,
                        color = SkySecondary
                    )
                    MacroProgressBar(
                        label = "Lipides",
                        currentGrams = state.macroSummary.fatGrams,
                        targetGrams = state.settings.fatTargetGrams,
                        color = AmberAccent
                    )
                }
            }
        }

        // Meal Selector + Clone Yesterday's Meal
        item {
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
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.cloneYesterdayMeal(state.selectedMealType) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cloner le repas d'hier (${state.selectedMealType.displayName})")
            }
        }

        // Open Food Facts Search Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Recherche Open Food Facts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            placeholder = { Text("Ex: flocons d'avoine, skyr...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.searchOpenFoodFacts() },
                            enabled = !state.isSearching
                        ) {
                            if (state.isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = "Rechercher")
                            }
                        }
                    }

                    if (state.searchResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        state.searchResults.take(6).forEach { product ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${product.brand.ifBlank { "OpenFoodFacts" }} • ${product.caloriesPer100g.toInt()} kcal / 100g (P:${product.proteinPer100g.toInt()} G:${product.carbsPer100g.toInt()} L:${product.fatPer100g.toInt()})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { productToPortion = product }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Ajouter", tint = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favorite Meals / Recipes
        if (state.favorites.isNotEmpty()) {
            item {
                Text(
                    text = "Recettes & Repas Favoris",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.favorites, key = { "fav_${it.id}" }) { fav ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(fav.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${fav.calories.toInt()} kcal • P:${fav.proteinGrams.toInt()}g G:${fav.carbsGrams.toInt()}g L:${fav.fatGrams.toInt()}g",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { viewModel.logFavorite(fav) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Ajouter favori", tint = EmeraldPrimary)
                            }
                            IconButton(onClick = { viewModel.deleteFavorite(fav.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Supprimer favori")
                            }
                        }
                    }
                }
            }
        }

        // Entries Grouped by Meal
        MealType.entries.forEach { meal ->
            val mealEntries = state.entries.filter { it.mealType == meal }
            val mealKcal = mealEntries.sumOf { it.calories }.toInt()
            item(key = "header_${meal.name}") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = meal.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$mealKcal kcal",
                        style = MaterialTheme.typography.labelMedium,
                        color = PurpleMacro,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (mealEntries.isEmpty()) {
                item(key = "empty_${meal.name}") {
                    Text(
                        text = "Aucun aliment enregistré.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(mealEntries, key = { "entry_${it.id}" }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.name} (${entry.servingGrams.toInt()}g)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${entry.calories.toInt()} kcal • P:${entry.proteinGrams.toInt()}g • G:${entry.carbsGrams.toInt()}g • L:${entry.fatGrams.toInt()}g",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteEntry(entry.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Supprimer")
                            }
                        }
                    }
                }
            }
        }
    }

    // Portion Dialog for OpenFoodFacts / Scanned Product
    productToPortion?.let { product ->
        var gramsText by remember(product) { mutableStateOf("100") }
        val grams = gramsText.toDoubleOrNull() ?: 100.0
        val factor = (grams / 100.0).coerceAtLeast(0.05)

        AlertDialog(
            onDismissRequest = {
                productToPortion = null
                viewModel.clearScannedProduct()
            },
            title = { Text(product.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (product.brand.isNotBlank()) {
                        Text(product.brand, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text("Portion (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Text(
                        text = "Total : ${(product.caloriesPer100g * factor).toInt()} kcal | " +
                            "P: ${(product.proteinPer100g * factor).toInt()}g • " +
                            "G: ${(product.carbsPer100g * factor).toInt()}g • " +
                            "L: ${(product.fatPer100g * factor).toInt()}g",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addProductToSelectedMeal(product, grams)
                    productToPortion = null
                }) {
                    Text("Ajouter (${state.selectedMealType.displayName})")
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
                            label = { Text("Calories (kcal)") },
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
                        Text("Enregistrer dans mes repas favoris")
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
                TextButton(onClick = { showManualDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}
