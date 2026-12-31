package com.fitbandtracker.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var bmr by remember { mutableStateOf(state.settings.bmrCalories.toString()) }
    var goalOffset by remember { mutableStateOf(state.settings.dailyCalorieGoalOffset.toString()) }
    var protein by remember { mutableStateOf(state.settings.proteinTargetGrams.toString()) }
    var carbs by remember { mutableStateOf(state.settings.carbsTargetGrams.toString()) }
    var fat by remember { mutableStateOf(state.settings.fatTargetGrams.toString()) }
    var baseWater by remember { mutableStateOf(state.settings.baseWaterTargetMl.toString()) }
    var baselineRhr by remember { mutableStateOf(state.settings.baselineRestingHr.toString()) }
    var quietStart by remember { mutableStateOf(state.settings.quietHoursStartHour.toString()) }
    var quietEnd by remember { mutableStateOf(state.settings.quietHoursEndHour.toString()) }
    var themeMode by remember { mutableStateOf(state.settings.darkThemeMode) }

    LaunchedEffect(state.settings) {
        bmr = state.settings.bmrCalories.toString()
        goalOffset = state.settings.dailyCalorieGoalOffset.toString()
        protein = state.settings.proteinTargetGrams.toString()
        carbs = state.settings.carbsTargetGrams.toString()
        fat = state.settings.fatTargetGrams.toString()
        baseWater = state.settings.baseWaterTargetMl.toString()
        baselineRhr = state.settings.baselineRestingHr.toString()
        quietStart = state.settings.quietHoursStartHour.toString()
        quietEnd = state.settings.quietHoursEndHour.toString()
        themeMode = state.settings.darkThemeMode
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Profil, Objectifs & Exports",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            state.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Theme Selector
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Apparence (Material 3)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "Système", "LIGHT" to "Clair", "DARK" to "Sombre").forEach { (key, label) ->
                            FilterChip(
                                selected = themeMode == key,
                                onClick = {
                                    themeMode = key
                                    viewModel.saveSettings(state.settings.copy(darkThemeMode = key))
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Metabolic & Macro Targets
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
                        text = "Métabolisme, Macros & Récupération",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bmr,
                            onValueChange = { bmr = it },
                            label = { Text("Métabolisme (BMR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalOffset,
                            onValueChange = { goalOffset = it },
                            label = { Text("Delta kcal (+/-)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = protein,
                            onValueChange = { protein = it },
                            label = { Text("Protéines (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbs,
                            onValueChange = { carbs = it },
                            label = { Text("Glucides (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fat,
                            onValueChange = { fat = it },
                            label = { Text("Lipides (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = baseWater,
                            onValueChange = { baseWater = it },
                            label = { Text("Eau de base (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = baselineRhr,
                            onValueChange = { baselineRhr = it },
                            label = { Text("FCR réf. (bpm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quietStart,
                            onValueChange = { quietStart = it },
                            label = { Text("Nuit début (h)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = quietEnd,
                            onValueChange = { quietEnd = it },
                            label = { Text("Nuit fin (h)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.saveSettings(
                                state.settings.copy(
                                    bmrCalories = (bmr.toIntOrNull() ?: 1750).coerceIn(1000, 4500),
                                    dailyCalorieGoalOffset = (goalOffset.toIntOrNull() ?: -250).coerceIn(-1200, 1200),
                                    proteinTargetGrams = (protein.toIntOrNull() ?: 140).coerceIn(30, 400),
                                    carbsTargetGrams = (carbs.toIntOrNull() ?: 220).coerceIn(20, 700),
                                    fatTargetGrams = (fat.toIntOrNull() ?: 70).coerceIn(20, 250),
                                    baseWaterTargetMl = (baseWater.toIntOrNull() ?: 2200).coerceIn(1000, 6000),
                                    baselineRestingHr = (baselineRhr.toIntOrNull() ?: 58).coerceIn(35, 100),
                                    quietHoursStartHour = (quietStart.toIntOrNull() ?: 22).coerceIn(0, 23),
                                    quietHoursEndHour = (quietEnd.toIntOrNull() ?: 7).coerceIn(0, 23),
                                    darkThemeMode = themeMode
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enregistrer les paramètres")
                    }
                }
            }
        }

        // Monthly CSV & PDF Export Card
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
                        text = "Export mensuel (30 derniers jours)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Partagez vos données de calories, macros, hydratation, pas, FCR, sommeil et séances.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.exportCsv { intent -> context.startActivity(intent) } },
                            enabled = !state.isExporting,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exporter CSV")
                        }
                        Button(
                            onClick = { viewModel.exportPdf { intent -> context.startActivity(intent) } },
                            enabled = !state.isExporting,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exporter PDF")
                        }
                    }
                }
            }
        }
    }
}
