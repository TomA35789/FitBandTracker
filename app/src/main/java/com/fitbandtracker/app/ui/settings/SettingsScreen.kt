package com.fitbandtracker.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.domain.usecase.FormatUtils
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkySecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthPermissionsResult(granted)
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDiagnostics()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Réglages & Mi Fitness", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            state.statusMessage?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Assistant Mi Fitness / Band 10 Pro (Detailed Diagnostic Card)
            item {
                val diag = state.diagnostics
                val hrDetected = diag.heartRateSamples24h > 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Watch, contentDescription = null, tint = if (hrDetected) EmeraldPrimary else SkySecondary)
                            Column {
                                Text("Assistant Mi Fitness (Band 10 Pro)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Permissions Health Connect : ${diag.grantedCount} / ${diag.totalPermissionsCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (diag.grantedCount == diag.totalPermissionsCount) EmeraldPrimary else AmberAccent
                                )
                            }
                        }

                        // Exact 24h BPM diagnostic for 5-min periodic measurements
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Diagnostic Fréquence Cardiaque (fenêtre 24 h)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (hrDetected) {
                                        "✓ ${FormatUtils.formatInt(diag.heartRateSamples24h)} mesures BPM détectées • Dernière : ${diag.latestHeartRateBpm ?: "--"} bpm (${FormatUtils.formatRelativeTime(diag.latestHeartRateTimeMillis)})"
                                    } else {
                                        "0 mesure BPM reçue sur les dernières 24 h. Vérifiez dans Mi Fitness → Profil → Données tierces → Health Connect que la « Fréquence cardiaque » est autorisée en écriture, puis synchronisez la montre."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (diag.grantedCount < diag.totalPermissionsCount) {
                                        healthPermissionLauncher.launch(viewModel.requiredHealthPermissions)
                                    } else {
                                        viewModel.syncNow()
                                    }
                                },
                                enabled = !state.isSyncing,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (diag.grantedCount < diag.totalPermissionsCount) "Autoriser" else "Synchroniser")
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (diag.isMiFitnessInstalled) {
                                OutlinedButton(
                                    onClick = { viewModel.createMiFitnessIntent()?.let { runCatching { context.startActivity(it) } } },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Ouvrir Mi Fitness")
                                }
                            }
                            OutlinedButton(
                                onClick = { runCatching { context.startActivity(viewModel.createHealthConnectSettingsIntent()) } },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Health Connect")
                            }
                        }
                    }
                }
            }

            // Theme Selector
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Apparence (Material You)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Profil métabolique & Objectifs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = baseWater,
                                onValueChange = { baseWater = it },
                                label = { Text("Eau base (ml)") },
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
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Export mensuel (30 jours)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Exportez vos calories, macros, hydratation, pas, BPM, sommeil et séances.",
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
                                Text("CSV")
                            }
                            Button(
                                onClick = { viewModel.exportPdf { intent -> context.startActivity(intent) } },
                                enabled = !state.isExporting,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF")
                            }
                        }
                    }
                }
            }
        }
    }
}
