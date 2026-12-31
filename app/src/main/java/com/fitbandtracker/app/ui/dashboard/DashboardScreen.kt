package com.fitbandtracker.app.ui.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.data.health.HealthConnectAvailability
import com.fitbandtracker.app.domain.usecase.FormatUtils
import com.fitbandtracker.app.ui.components.AnimatedCalorieRing
import com.fitbandtracker.app.ui.components.CompactTrendsCard
import com.fitbandtracker.app.ui.components.HeartRateSparkline
import com.fitbandtracker.app.ui.components.MiniRingIndicator
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkySecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenScanner: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewModel.onHealthPermissionsResult(granted)
    }

    // Automatic sync when returning from Mi Fitness or unlocking phone
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onScreenResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    PullToRefreshBox(
        isRefreshing = state.isSyncing,
        onRefresh = {
            if (state.hasHealthPermissions) {
                viewModel.syncBand10Pro(silent = false)
            } else if (state.healthConnectAvailability == HealthConnectAvailability.AVAILABLE) {
                healthPermissionLauncher.launch(viewModel.requiredHealthPermissions)
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Minimalist Header: Greeting + Date + Discreet Mi Fitness Pill + Scanner + Settings
            item {
                val bio = state.todayBiometrics
                val hasSyncedData = (bio?.steps ?: 0) > 0 || bio?.latestHeartRateBpm != null
                val pillColor = when {
                    hasSyncedData -> EmeraldPrimary
                    state.hasHealthPermissions -> SkySecondary
                    else -> AmberAccent
                }
                val pillLabel = when {
                    state.isSyncing -> "Synchro…"
                    hasSyncedData -> "Mi Fitness"
                    state.hasHealthPermissions -> "En attente"
                    else -> "Lier Band 10"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.greetingFrench(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = FormatUtils.formatTodayFrenchLong(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pillColor.copy(alpha = 0.14f),
                            modifier = Modifier.clickable {
                                if (!state.hasHealthPermissions && state.healthConnectAvailability == HealthConnectAvailability.AVAILABLE) {
                                    healthPermissionLauncher.launch(viewModel.requiredHealthPermissions)
                                } else {
                                    onOpenSettings()
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                                Text(
                                    text = pillLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pillColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        IconButton(onClick = onOpenScanner) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = "Scanner code-barres"
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Réglages"
                            )
                        }
                    }
                }
            }

            // 2. Hero Calorie Balance Card (Today / 7-day smooth toggle)
            item {
                val budget = state.calorieBudget
                val isWeekly = state.showWeeklyCalorieMode
                val displayedRemaining = if (isWeekly) budget.weeklyBalance else budget.remainingToday
                val ringProgress = if (isWeekly) {
                    if (budget.weeklyTargetTotal > 0) budget.weeklyConsumedTotal.toFloat() / budget.weeklyTargetTotal.toFloat() else 0f
                } else {
                    if (budget.dynamicDailyBudget > 0) budget.consumedToday.toFloat() / budget.dynamicDailyBudget.toFloat() else 0f
                }
                val ringColor = if (displayedRemaining >= 0) EmeraldPrimary else CoralError

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Balance calorique",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !isWeekly,
                                    onClick = { viewModel.setWeeklyCalorieMode(false) },
                                    label = { Text("Jour") }
                                )
                                FilterChip(
                                    selected = isWeekly,
                                    onClick = { viewModel.setWeeklyCalorieMode(true) },
                                    label = { Text("7 jours") }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedCalorieRing(
                            remainingCalories = displayedRemaining,
                            progressFraction = ringProgress,
                            ringColor = ringColor,
                            label = if (isWeekly) "kcal solde 7 j" else "kcal restantes"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        val summaryLine = if (isWeekly) {
                            "Moyenne autorisée ${FormatUtils.formatInt(budget.weeklySmoothedDailyAllowance)} kcal/j • Consommé ${FormatUtils.formatInt(budget.weeklyConsumedTotal)}"
                        } else {
                            "Consommé ${FormatUtils.formatInt(budget.consumedToday)} • Brûlé ${FormatUtils.formatInt(budget.totalBurnedEstimate)} (dont ${FormatUtils.formatInt(budget.activeCaloriesFromBand)} actifs)"
                        }
                        Text(
                            text = summaryLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Airy 2x2 Essential Metrics Grid (HR 24h + Hydration + Steps + Morning Recovery)
            item {
                val bio = state.todayBiometrics
                val hydration = state.hydrationStatus
                val recovery = state.recoveryScore

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Tile 1: Heart Rate (5-min Mi Fitness rolling 24h + BLE live)
                        HeartRateDashboardTile(
                            latestBpm = state.bleState.currentBpm ?: bio?.latestHeartRateBpm ?: bio?.avgHeartRate,
                            relativeTime = if (state.bleState.currentBpm != null) {
                                "En direct (BLE)"
                            } else {
                                FormatUtils.formatRelativeTime(bio?.latestHeartRateTimeMillis)
                            },
                            minBpm = bio?.minHeartRate,
                            restingBpm = bio?.restingHeartRate,
                            maxBpm = bio?.maxHeartRate,
                            sparkline = bio?.heartRateSparkline.orEmpty(),
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )

                        // Tile 2: Adaptive Hydration + 1-tap +250 ml
                        HydrationDashboardTile(
                            consumedMl = hydration.consumedMl,
                            targetMl = hydration.totalTargetMl,
                            progress = hydration.progressFraction,
                            onQuickAdd = { viewModel.quickAddWater(250) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Tile 3: Steps with subtle progress ring
                        StepsDashboardTile(
                            steps = bio?.steps ?: 0,
                            goalSteps = 10_000,
                            modifier = Modifier.weight(1f)
                        )

                        // Tile 4: Morning Recovery Score / 100
                        RecoveryDashboardTile(
                            score = recovery.score,
                            statusLabel = recovery.statusLabel,
                            recommendation = recovery.recommendation,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Compact Single Trends Card (7j / 30j + Metric switch)
            item {
                CompactTrendsCard(
                    points = state.trendPoints,
                    selectedDays = state.selectedTrendDays,
                    selectedMetric = state.selectedTrendMetric,
                    onSelectDays = { viewModel.selectTrendDays(it) },
                    onSelectMetric = { viewModel.selectTrendMetric(it) }
                )
            }
        }
    }
}

@Composable
private fun HeartRateDashboardTile(
    latestBpm: Int?,
    relativeTime: String,
    minBpm: Int?,
    restingBpm: Int?,
    maxBpm: Int?,
    sparkline: List<Int>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animBpm by animateIntAsState(
        targetValue = latestBpm ?: 0,
        animationSpec = tween(500),
        label = "bpmCounter"
    )

    Card(
        modifier = modifier
            .height(176.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoralError, modifier = Modifier.size(16.dp))
                Text(
                    text = "Rythme cardiaque",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (latestBpm != null) "$animBpm" else "--",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "bpm",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralError,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                Text(
                    text = relativeTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HeartRateSparkline(
                values = sparkline,
                lineColor = CoralError,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
            )

            Text(
                text = "Min ${minBpm ?: "--"} • Rep ${restingBpm ?: "--"} • Max ${maxBpm ?: "--"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HydrationDashboardTile(
    consumedMl: Int,
    targetMl: Int,
    progress: Float,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animWater by animateIntAsState(targetValue = consumedMl, animationSpec = tween(500), label = "waterCounter")
    val animProgress by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), animationSpec = tween(500), label = "waterProgress")

    Card(
        modifier = modifier.height(176.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = SkySecondary, modifier = Modifier.size(16.dp))
                Text(
                    text = "Hydratation",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                Text(
                    text = "${FormatUtils.formatInt(animWater)} ml",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "sur ${FormatUtils.formatInt(targetMl)} ml",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { animProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = SkySecondary,
                trackColor = SkySecondary.copy(alpha = 0.16f)
            )

            FilledTonalButton(
                onClick = onQuickAdd,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("250 ml", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun StepsDashboardTile(
    steps: Int,
    goalSteps: Int,
    modifier: Modifier = Modifier
) {
    val animSteps by animateIntAsState(targetValue = steps, animationSpec = tween(500), label = "stepsCounter")
    val progress = (steps.toFloat() / goalSteps.toFloat()).coerceIn(0f, 1f)

    Card(
        modifier = modifier.height(148.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pas du jour",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MiniRingIndicator(progress = progress, color = EmeraldPrimary, size = 34.dp)
            }

            Column {
                Text(
                    text = FormatUtils.formatInt(animSteps),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Objectif ${FormatUtils.formatInt(goalSteps)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecoveryDashboardTile(
    score: Int,
    statusLabel: String,
    recommendation: String,
    modifier: Modifier = Modifier
) {
    val animScore by animateIntAsState(targetValue = score, animationSpec = tween(600), label = "recoveryScore")
    val scoreColor = when {
        score >= 80 -> EmeraldPrimary
        score >= 60 -> SkySecondary
        score >= 40 -> AmberAccent
        score > 0 -> CoralError
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = modifier.height(148.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Forme matin",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scoreColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (score > 0) "$animScore / 100" else "--",
                        style = MaterialTheme.typography.labelSmall,
                        color = scoreColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = recommendation,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
