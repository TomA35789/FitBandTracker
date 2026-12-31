package com.fitbandtracker.app.ui.dashboard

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.data.health.HealthConnectAvailability
import com.fitbandtracker.app.ui.components.CalorieComparisonTrendChart
import com.fitbandtracker.app.ui.components.MetricLineTrendChart
import com.fitbandtracker.app.ui.components.MetricSummaryCard
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.PurpleMacro
import com.fitbandtracker.app.ui.theme.SkySecondary

@Composable
fun DashboardScreen(
    onOpenScanner: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showMiFitnessGuide by remember { mutableStateOf(false) }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthPermissionsResult(granted)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Quick Scanner & Sync
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FitBandTracker",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mi Fitness • Band 10 Pro • ${state.todayDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenScanner) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scanner",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = {
                            if (state.healthConnectAvailability == HealthConnectAvailability.AVAILABLE) {
                                if (state.hasHealthPermissions) {
                                    viewModel.syncBand10Pro()
                                } else {
                                    healthPermissionLauncher.launch(viewModel.requiredHealthPermissions)
                                }
                            } else {
                                viewModel.syncBand10Pro()
                            }
                        },
                        enabled = !state.isSyncing
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = "Sync", modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.hasHealthPermissions) "Synchro" else "Lier")
                    }
                }
            }
        }

        // Dedicated Mi Fitness <-> Health Connect Bridge Card
        item {
            val bio = state.todayBiometrics
            val hasTodayMiData = (bio?.steps ?: 0) > 0 || bio?.avgHeartRate != null || (bio?.activeCalories ?: 0) > 0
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Watch,
                                contentDescription = null,
                                tint = if (hasTodayMiData) EmeraldPrimary else SkySecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Liaison Mi Fitness (Band 10 Pro)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        !state.hasHealthPermissions -> "Autorisez Health Connect pour importer Mi Fitness"
                                        hasTodayMiData -> "Synchronisé via Mi Fitness → Health Connect"
                                        else -> "Connecté — en attente des données Mi Fitness du jour"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hasTodayMiData) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = { showMiFitnessGuide = !showMiFitnessGuide }) {
                            Text(if (showMiFitnessGuide) "Masquer" else "Aide")
                        }
                    }

                    state.syncStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.isMiFitnessInstalled) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.createMiFitnessIntent()?.let { runCatching { context.startActivity(it) } }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ouvrir Mi Fitness")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(viewModel.createHealthConnectSettingsIntent()) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Health Connect")
                        }
                    }

                    if (showMiFitnessGuide || (!hasTodayMiData && state.hasHealthPermissions)) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Comment synchroniser Mi Fitness (pas, BPM, sommeil, séances) :",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "1. Ouvrez Mi Fitness → onglet Profil → Données tierces / Applications connectées → Health Connect → activez tout.",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "2. Synchronisez votre Band 10 Pro dans Mi Fitness (glissez vers le bas).",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "3. Revenez ici et appuyez sur « Synchro » : vos BPM, pas, calories actives, sommeil et séances apparaissent automatiquement.",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Calorie Balance + 7-Day Smoothing Card
        item {
            val budget = state.calorieBudget
            val progress = if (budget.dynamicDailyBudget > 0) {
                (budget.consumedToday.toFloat() / budget.dynamicDailyBudget.toFloat()).coerceIn(0f, 1f)
            } else 0f

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Balance Calorique Dynamique",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = AmberAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${budget.remainingToday} kcal",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (budget.remainingToday >= 0) EmeraldPrimary else CoralError
                            )
                            Text(
                                text = "Budget restant aujourd'hui",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Budget : ${budget.dynamicDailyBudget} kcal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "BMR ${budget.baseBmrAndDailyTarget} + Actif ${budget.activeCaloriesFromBand}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = if (budget.remainingToday >= 0) EmeraldPrimary else CoralError,
                        trackColor = EmeraldPrimary.copy(alpha = 0.2f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Consommé : ${budget.consumedToday} kcal", style = MaterialTheme.typography.bodyMedium)
                        Text(text = "Brûlé : ${budget.totalBurnedEstimate} kcal", style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Lissage sur 7 jours",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Moyenne autorisée : ${budget.weeklySmoothedDailyAllowance} kcal/j",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                val sign = if (budget.weeklyBalance >= 0) "+" else ""
                                Text(
                                    text = "$sign${budget.weeklyBalance} kcal",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (budget.weeklyBalance >= 0) EmeraldPrimary else CoralError
                                )
                                Text(
                                    text = "Solde hebdo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Morning Recovery Score Card
        item {
            val recovery = state.recoveryScore
            val scoreColor = when {
                recovery.score >= 80 -> EmeraldPrimary
                recovery.score >= 60 -> SkySecondary
                recovery.score >= 40 -> AmberAccent
                recovery.score > 0 -> CoralError
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (recovery.score > 0) "${recovery.score}" else "--",
                            style = MaterialTheme.typography.headlineLarge,
                            color = scoreColor
                        )
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Score de Récupération Matinal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = recovery.statusLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = recovery.recommendation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Biometric & Hydration Grid (2x2)
        item {
            val bio = state.todayBiometrics
            val hrMain = state.bleState.currentBpm?.let { "$it bpm (BLE)" }
                ?: bio?.avgHeartRate?.let { "$it bpm" }
                ?: "-- bpm"
            val hrSub = "Repos: ${bio?.restingHeartRate ?: "--"} • Max: ${bio?.maxHeartRate ?: "--"}"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricSummaryCard(
                    title = "Fréquence cardiaque",
                    value = hrMain,
                    subtitle = hrSub,
                    icon = Icons.Rounded.Favorite,
                    accentColor = CoralError,
                    modifier = Modifier.weight(1f)
                )
                MetricSummaryCard(
                    title = "Pas du jour",
                    value = "${bio?.steps ?: 0}",
                    subtitle = "Mi Fitness",
                    icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                    accentColor = EmeraldPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val hydration = state.hydrationStatus
                MetricSummaryCard(
                    title = "Hydratation",
                    value = "${hydration.consumedMl} ml",
                    subtitle = "Obj. ${hydration.totalTargetMl} ml (+${hydration.workoutBonusMl} sport)",
                    icon = Icons.Rounded.WaterDrop,
                    accentColor = SkySecondary,
                    modifier = Modifier.weight(1f)
                )
                val sleepMin = bio?.sleepDurationMinutes ?: 0
                val sleepText = if (sleepMin > 0) "${sleepMin / 60}h${(sleepMin % 60).toString().padStart(2, '0')}" else "--"
                MetricSummaryCard(
                    title = "Sommeil",
                    value = sleepText,
                    subtitle = "Profond ${bio?.deepSleepMinutes ?: 0}m • REM ${bio?.remSleepMinutes ?: 0}m",
                    icon = Icons.Rounded.Bedtime,
                    accentColor = PurpleMacro,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.quickAddWater(250) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = SkySecondary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ajout rapide +250 ml d'eau")
            }
        }

        // 7-day / 30-day Trend Charts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tendances",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = state.selectedTrendDays == 7,
                    onClick = { viewModel.selectTrendDays(7) },
                    label = { Text("7 jours") }
                )
                FilterChip(
                    selected = state.selectedTrendDays == 30,
                    onClick = { viewModel.selectTrendDays(30) },
                    label = { Text("30 jours") }
                )
            }
        }

        item { CalorieComparisonTrendChart(points = state.trendPoints) }

        item {
            MetricLineTrendChart(
                title = "Pas (${state.selectedTrendDays} jours)",
                unit = "pas",
                values = state.trendPoints.map { it.label to it.steps },
                lineColor = EmeraldPrimary
            )
        }

        item {
            MetricLineTrendChart(
                title = "Hydratation (${state.selectedTrendDays} jours)",
                unit = "ml",
                values = state.trendPoints.map { it.label to it.waterMl },
                lineColor = SkySecondary
            )
        }
    }
}
