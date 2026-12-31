package com.fitbandtracker.app.ui.workouts

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.fitbandtracker.app.domain.model.MuscleGroup
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import com.fitbandtracker.app.domain.usecase.FormatUtils
import com.fitbandtracker.app.ui.components.BodyMuscleDiagramCard
import com.fitbandtracker.app.ui.components.EmptyStateCard
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkySecondary

@Composable
fun WorkoutsScreen(
    viewModel: WorkoutsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Séances & BPM, 1 = Exercices & Schéma (API)
    var showCreateDialog by remember { mutableStateOf(false) }

    val blePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            viewModel.startBleScan()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Sport & Musculation",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.workouts.size} séance(s) • API wger & Mi Fitness",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = { showCreateDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Séance")
            }
        }

        state.feedbackMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Séances & BPM") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Exercices & Schéma") })
        }

        when (selectedTab) {
            0 -> WorkoutsSessionsTab(
                state = state,
                onRequestBleScan = { blePermissionLauncher.launch(blePermissions) },
                onStopBleScan = { viewModel.stopBleScan() },
                onConnectBle = { viewModel.connectBleDevice(it) },
                onDisconnectBle = { viewModel.disconnectBle() },
                onSelectWorkout = { viewModel.selectWorkout(it) },
                onDeleteWorkout = { viewModel.deleteWorkout(it) },
                onExerciseChanged = { ex, date -> viewModel.loadPreviousPerformanceForExercise(ex, date) },
                onAddSet = { wId, date, ex, setNum, wKg, reps ->
                    viewModel.addStrengthSet(wId, date, ex, setNum, wKg, reps)
                },
                onDeleteSet = { viewModel.deleteStrengthSet(it) },
                onOpenExerciseCatalog = { selectedTab = 1 }
            )

            1 -> ExerciseAtlasTab(
                state = state,
                onSelectMuscle = { viewModel.selectMuscleFilter(it) },
                onSearchChange = { viewModel.updateExerciseSearchQuery(it) },
                onSelectExercise = { viewModel.selectCatalogExercise(it) },
                onAddExerciseToWorkout = { ex ->
                    viewModel.addCatalogExerciseToWorkout(ex)
                    selectedTab = 0
                }
            )
        }
    }

    if (showCreateDialog) {
        var selectedType by remember { mutableStateOf(WorkoutType.STRENGTH) }
        var title by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("45") }
        var calories by remember { mutableStateOf("350") }
        var avgHr by remember {
            mutableStateOf(
                (state.bleState.currentBpm ?: state.todayBiometrics?.avgHeartRate)?.toString().orEmpty()
            )
        }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nouvelle séance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WorkoutType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.displayName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Titre (ex: Push / Footing 10km)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = duration,
                            onValueChange = { duration = it },
                            label = { Text("Durée (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = calories,
                            onValueChange = { calories = it },
                            label = { Text("Calories") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = avgHr,
                        onValueChange = { avgHr = it },
                        label = { Text("FC moyenne (bpm, optionnel)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / zones de FC") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createWorkout(
                        type = selectedType,
                        title = title,
                        durationMinutes = duration.toIntOrNull() ?: 45,
                        caloriesBurned = calories.toIntOrNull() ?: 300,
                        avgHr = avgHr.toIntOrNull(),
                        maxHr = avgHr.toIntOrNull()?.plus(15),
                        notes = notes
                    )
                    showCreateDialog = false
                }) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Annuler") }
            }
        )
    }
}

@Composable
private fun WorkoutsSessionsTab(
    state: WorkoutsUiState,
    onRequestBleScan: () -> Unit,
    onStopBleScan: () -> Unit,
    onConnectBle: (String) -> Unit,
    onDisconnectBle: () -> Unit,
    onSelectWorkout: (Long?) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    onExerciseChanged: (String, String) -> Unit,
    onAddSet: (Long, String, String, Int, Double, Int) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onOpenExerciseCatalog: () -> Unit
) {
    val selectedWorkout = state.workouts.find { it.id == state.selectedWorkoutId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Heart Rate Card: BLE Live + Mi Fitness Health Connect BPM
        item {
            val ble = state.bleState
            val bio = state.todayBiometrics
            val displayBpm = ble.currentBpm ?: bio?.latestHeartRateBpm ?: bio?.avgHeartRate
            val hrSource = when {
                ble.currentBpm != null -> "BLE temps réel (${ble.deviceName ?: "Band 10 Pro"})"
                bio?.latestHeartRateBpm != null -> "Mi Fitness • ${FormatUtils.formatRelativeTime(bio.latestHeartRateTimeMillis)} • Repos ${bio.restingHeartRate ?: "--"} / Max ${bio.maxHeartRate ?: "--"}"
                bio?.avgHeartRate != null -> "Mi Fitness (Health Connect) • Repos ${bio.restingHeartRate ?: "--"} / Max ${bio.maxHeartRate ?: "--"}"
                else -> ble.statusMessage
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (ble.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = if (ble.isConnected) EmeraldPrimary else SkySecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Fréquence Cardiaque (Band 10 Pro)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = hrSource,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoralError)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = displayBpm?.let { "$it bpm" } ?: "--",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CoralError
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ble.isConnected) {
                            OutlinedButton(onClick = onDisconnectBle) { Text("Déconnecter BLE") }
                        } else if (ble.isScanning) {
                            OutlinedButton(onClick = onStopBleScan) { Text("Arrêter le scan") }
                        } else {
                            Button(onClick = onRequestBleScan) { Text("Scanner Band 10 Pro (BLE)") }
                        }
                    }

                    if (state.discoveredBleDevices.isNotEmpty() && !ble.isConnected) {
                        state.discoveredBleDevices.take(6).forEach { (name, address) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onConnectBle(address) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, fontWeight = FontWeight.Medium)
                                Text("Connecter →", style = MaterialTheme.typography.labelMedium, color = SkySecondary)
                            }
                        }
                    }
                }
            }
        }

        // Progressive Overload + Live Session Body Diagram
        if (selectedWorkout != null) {
            if (state.sessionPrimaryMuscles.isNotEmpty()) {
                item {
                    BodyMuscleDiagramCard(
                        title = "Zones travaillées — ${selectedWorkout.title}",
                        primaryMuscles = state.sessionPrimaryMuscles,
                        secondaryMuscles = state.sessionSecondaryMuscles
                    )
                }
            }

            item {
                ProgressiveOverloadCard(
                    workout = selectedWorkout,
                    prefillExerciseName = state.prefillExerciseName,
                    sets = state.selectedWorkoutSets,
                    previousPerformance = state.previousPerformance,
                    knownExercises = state.knownExercises,
                    onExerciseChanged = { ex -> onExerciseChanged(ex, selectedWorkout.date) },
                    onAddSet = { exercise, setNum, weight, reps ->
                        onAddSet(selectedWorkout.id, selectedWorkout.date, exercise, setNum, weight, reps)
                    },
                    onDeleteSet = onDeleteSet,
                    onOpenCatalog = onOpenExerciseCatalog,
                    onClose = { onSelectWorkout(null) }
                )
            }
        }

        // Workout History
        item {
            Text(
                text = "Historique des séances (Manuel & Mi Fitness)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.workouts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FitnessCenter,
                    title = "Aucune séance enregistrée",
                    subtitle = "Créez une séance, choisissez un exercice dans « Exercices & Schéma », ou synchronisez Mi Fitness.",
                    accentColor = EmeraldPrimary
                )
            }
        } else {
            items(state.workouts, key = { it.id }) { workout ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (workout.type == WorkoutType.STRENGTH) {
                                onSelectWorkout(workout.id)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.FitnessCenter,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(workout.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${workout.date} • ${workout.type.displayName} • ${workout.durationMinutes} min • ${workout.caloriesBurned} kcal",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (workout.avgHeartRate != null || workout.maxHeartRate != null) {
                                Text(
                                    text = "FC moy: ${workout.avgHeartRate ?: "--"} bpm • Max: ${workout.maxHeartRate ?: "--"} bpm (${workout.source})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralError
                                )
                            }
                            if (workout.type == WorkoutType.STRENGTH) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Appuyez pour voir le schéma musculaire & la surcharge progressive →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkySecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteWorkout(workout.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Supprimer séance")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseAtlasTab(
    state: WorkoutsUiState,
    onSelectMuscle: (MuscleGroup?) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectExercise: (com.fitbandtracker.app.domain.model.ExerciseCatalogItem) -> Unit,
    onAddExerciseToWorkout: (com.fitbandtracker.app.domain.model.ExerciseCatalogItem) -> Unit
) {
    val activeExercise = state.selectedCatalogExercise
    val diagramPrimary = activeExercise?.primaryMuscles
        ?: state.selectedMuscleFilter?.let { setOf(it) }
        ?: emptySet()
    val diagramSecondary = activeExercise?.secondaryMuscles ?: emptySet()
    val diagramTitle = activeExercise?.name
        ?: state.selectedMuscleFilter?.let { "Ciblage : ${it.displayName}" }
        ?: "Schéma des muscles travaillés"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Body Muscle Diagram
        item {
            BodyMuscleDiagramCard(
                title = diagramTitle,
                primaryMuscles = diagramPrimary,
                secondaryMuscles = diagramSecondary
            )
        }

        // Selected Exercise Details + 1-click Add to Workout
        if (activeExercise != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${activeExercise.name} (${activeExercise.equipment})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (activeExercise.description.isNotBlank()) {
                            Text(
                                text = activeExercise.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onAddExerciseToWorkout(activeExercise) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ajouter cet exercice à ma séance")
                        }
                    }
                }
            }
        }

        // Muscle Group Filter Chips (queries wger Exercise API)
        item {
            Text(
                text = "Filtrer par partie du corps (API wger)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedMuscleFilter == null,
                    onClick = { onSelectMuscle(null) },
                    label = { Text("Tous") }
                )
                MuscleGroup.entries.forEach { muscle ->
                    FilterChip(
                        selected = state.selectedMuscleFilter == muscle,
                        onClick = { onSelectMuscle(muscle) },
                        label = { Text(muscle.displayName) }
                    )
                }
            }
        }

        // Exercise Search Bar
        item {
            OutlinedTextField(
                value = state.exerciseSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Rechercher un exercice (ex: squat, développé, rowing...)") },
                singleLine = true,
                leadingIcon = {
                    if (state.isLoadingExercises) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                },
                trailingIcon = {
                    if (state.exerciseSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Catalog List
        items(state.catalogExercises, key = { it.id }) { exercise ->
            val isSelected = activeExercise?.id == exercise.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectExercise(exercise) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exercise.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        val musclesText = exercise.primaryMuscles.joinToString(", ") { it.displayName }
                        Text(
                            text = "$musclesText • ${exercise.equipment}" + if (exercise.fromApi) " • wger" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onAddExerciseToWorkout(exercise) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Ajouter à ma séance", tint = EmeraldPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressiveOverloadCard(
    workout: WorkoutSession,
    prefillExerciseName: String,
    sets: List<com.fitbandtracker.app.domain.model.StrengthSet>,
    previousPerformance: com.fitbandtracker.app.domain.model.ExercisePreviousPerformance?,
    knownExercises: List<String>,
    onExerciseChanged: (String) -> Unit,
    onAddSet: (String, Int, Double, Int) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onOpenCatalog: () -> Unit,
    onClose: () -> Unit
) {
    var exerciseName by remember { mutableStateOf(prefillExerciseName) }
    var weightText by remember { mutableStateOf("60") }
    var repsText by remember { mutableStateOf("10") }

    LaunchedEffect(prefillExerciseName) {
        if (prefillExerciseName.isNotBlank()) {
            exerciseName = prefillExerciseName
        }
    }

    val nextSetNumber = sets.count { it.exerciseName.equals(exerciseName.trim(), ignoreCase = true) } + 1

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Surcharge Progressive — ${workout.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onClose) { Text("Fermer") }
            }

            OutlinedButton(
                onClick = onOpenCatalog,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Choisir un exercice avec schéma musculaire (API wger)")
            }

            if (knownExercises.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    knownExercises.take(8).forEach { ex ->
                        FilterChip(
                            selected = exerciseName.equals(ex, ignoreCase = true),
                            onClick = {
                                exerciseName = ex
                                onExerciseChanged(ex)
                            },
                            label = { Text(ex) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = exerciseName,
                onValueChange = {
                    exerciseName = it
                    onExerciseChanged(it)
                },
                label = { Text("Exercice (ex: Développé couché, Squat)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (previousPerformance != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Séance précédente (${previousPerformance.previousDate}) :",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AmberAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val summary = previousPerformance.sets.joinToString("  |  ") {
                            "S${it.setNumber}: ${it.weightKg} kg × ${it.reps}"
                        }
                        Text(summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Charge (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it },
                    label = { Text("Répétitions") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    onAddSet(
                        exerciseName,
                        nextSetNumber,
                        weightText.toDoubleOrNull() ?: 0.0,
                        repsText.toIntOrNull() ?: 1
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = exerciseName.isNotBlank()
            ) {
                Text("Ajouter Série #$nextSetNumber")
            }

            if (sets.isNotEmpty()) {
                sets.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${s.exerciseName} — S${s.setNumber} : ${s.weightKg} kg × ${s.reps} reps",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        IconButton(onClick = { onDeleteSet(s.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Supprimer série", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
