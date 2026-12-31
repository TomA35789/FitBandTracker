package com.fitbandtracker.app.ui.hydration

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitbandtracker.app.domain.usecase.FormatUtils
import com.fitbandtracker.app.ui.components.EmptyStateCard
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkyLight
import com.fitbandtracker.app.ui.theme.SkySecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrationScreen(
    viewModel: HydrationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val status = state.status
    val settings = state.settings
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.sendTestInteractiveNotification()
        }
    }

    val animConsumed by animateIntAsState(
        targetValue = status.consumedMl,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "hydrationConsumed"
    )
    val animProgress by animateFloatAsState(
        targetValue = status.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "hydrationProgress"
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Hydratation",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Objectif adaptatif ajusté après vos séances",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Large Fluid Water Gauge Card
            item {
                val activeColor = if (status.isGoalReached) EmeraldPrimary else SkySecondary
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 14.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                val topLeft = Offset(inset, inset)

                                drawArc(
                                    color = activeColor.copy(alpha = 0.14f),
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(SkyLight, activeColor)),
                                    startAngle = 135f,
                                    sweepAngle = 270f * animProgress,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = activeColor, modifier = Modifier.size(22.dp))
                                Text(
                                    text = "${FormatUtils.formatInt(animConsumed)} ml",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "sur ${FormatUtils.formatInt(status.totalTargetMl)} ml",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (status.workoutBonusMl > 0) {
                                "Base ${FormatUtils.formatInt(status.baseTargetMl)} ml + Bonus sport +${FormatUtils.formatInt(status.workoutBonusMl)} ml"
                            } else if (status.isGoalReached) {
                                "Objectif atteint ! Rappels suspendus pour aujourd'hui."
                            } else {
                                "Encore ${FormatUtils.formatInt(status.remainingMl)} ml pour atteindre votre objectif."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status.isGoalReached) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.addWater(250) },
                                modifier = Modifier.weight(1f)
                            ) { Text("+250 ml") }
                            Button(
                                onClick = { viewModel.addWater(500) },
                                modifier = Modifier.weight(1f)
                            ) { Text("+500 ml") }
                            FilledTonalButton(
                                onClick = { viewModel.addWater(750) },
                                modifier = Modifier.weight(1f)
                            ) { Text("+750 ml") }
                        }
                    }
                }
            }

            // Smart Reminders Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rappels intelligents",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Heures calmes ${settings.quietHoursStartHour}h–${settings.quietHoursEndHour}h • Bonus +15 min post-séance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.waterRemindersEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateReminderSettings(
                                        enabled = enabled,
                                        intervalMinutes = settings.reminderIntervalMinutes,
                                        quietStart = settings.quietHoursStartHour,
                                        quietEnd = settings.quietHoursEndHour
                                    )
                                }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(60, 90, 120).forEach { interval ->
                                FilterChip(
                                    selected = settings.reminderIntervalMinutes == interval,
                                    onClick = {
                                        viewModel.updateReminderSettings(
                                            enabled = settings.waterRemindersEnabled,
                                            intervalMinutes = interval,
                                            quietStart = settings.quietHoursStartHour,
                                            quietEnd = settings.quietHoursEndHour
                                        )
                                    },
                                    label = { Text("Toutes les $interval min") }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestInteractiveNotification()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Tester la notification (+250 / +500 ml)")
                        }
                    }
                }
            }

            // Today's Logs with Swipe-to-delete + Undo
            item {
                Text(
                    text = "Journal du jour",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (state.logs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.WaterDrop,
                        title = "Aucun verre enregistré",
                        subtitle = "Ajoutez votre premier verre d'eau ci-dessus — votre objectif s'ajuste automatiquement après chaque séance de sport.",
                        accentColor = SkySecondary
                    )
                }
            } else {
                items(state.logs, key = { it.id }) { log ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                val deletedAmount = log.amountMl
                                viewModel.deleteLog(log.id)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar(
                                        message = "+$deletedAmount ml supprimé",
                                        actionLabel = "Annuler",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreLog(deletedAmount)
                                    }
                                }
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
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = SkySecondary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "+${FormatUtils.formatInt(log.amountMl)} ml",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = FormatUtils.formatTime(log.timestampMillis),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    val amt = log.amountMl
                                    viewModel.deleteLog(log.id)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "+$amt ml supprimé",
                                            actionLabel = "Annuler",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreLog(amt)
                                        }
                                    }
                                }) {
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
