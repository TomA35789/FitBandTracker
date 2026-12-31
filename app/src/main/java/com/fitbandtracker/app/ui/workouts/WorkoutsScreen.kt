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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import com.fitbandtracker.app.ui.theme.AmberAccent
import com.fitbandtracker.app.ui.theme.CoralError
import com.fitbandtracker.app.ui.theme.EmeraldPrimary
import com.fitbandtracker.app.ui.theme.SkySecondary

@Composable
fun WorkoutsScreen(
    viewModel: WorkoutsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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

    val selectedWorkout = state.workouts.find { it.id == state.selectedWorkoutId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Séances de Sport",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${state.workouts.size} séance(s) enregistrée(s)",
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
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // BLE Live Heart Rate Card (0x180D)
        item {
            val ble = state.bleState
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (ble.isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = if (ble.isConnected) EmeraldPrimary else SkySecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "FC en direct BLE (Band 10 Pro)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ble.statusMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (ble.currentBpm != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoralError)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${ble.currentBpm}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralError
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ble.isConnected) {
                            OutlinedButton(onClick = { viewModel.disconnectBle() }) {
                                Text("Déconnecter")
                            }
                        } else if (ble.isScanning) {
                            OutlinedButton(onClick = { viewModel.stopBleScan() }) {
                                Text("Arrêter le scan")
                            }
                        } else {
                            Button(onClick = { blePermissionLauncher.launch(blePermissions) }) {
                                Text("Scanner capteur 0x180D")
                            }
                        }
                    }

                    if (state.discoveredBleDevices.isNotEmpty() && !ble.isConnected) {
                        Spacer(modifier = Modifier.height(8.dp))
                        state.discoveredBleDevices.forEach { (name, address) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.connectBleDevice(address) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, fontWeight = FontWeight.Medium)
                                Text(address, style = MaterialTheme.typography.labelMedium, color = SkySecondary)
                            }
                        }
                    }
                }
            }
        }

        // Progressive Overload Panel for Selected Strength Workout
        if (selectedWorkout != null) {
            item {
                ProgressiveOverloadCard(
                    workout = selectedWorkout,
                    sets = state.selectedWorkoutSets,
                    previousPerformance = state.previousPerformance,
                    knownExercises = state.knownExercises,
                    onExerciseChanged = { ex ->
                        viewModel.loadPreviousPerformanceForExercise(ex, selectedWorkout.date)
                    },
                    onAddSet = { exercise, setNum, weight, reps ->
                        viewModel.addStrengthSet(
                            workoutId = selectedWorkout.id,
                            workoutDate = selectedWorkout.date,
                            exerciseName = exercise,
                            setNumber = setNum,
                            weightKg = weight,
                            reps = reps
                        )
                    },
                    onDeleteSet = { viewModel.deleteStrengthSet(it) },
                    onClose = { viewModel.selectWorkout(null) }
                )
            }
        }

        // Workout History
        item {
            Text(
                text = "Historique des séances",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.workouts.isEmpty()) {
            item {
                Text(
                    text = "Aucune séance enregistrée. Créez une séance ou synchronisez votre Band 10 Pro.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.workouts, key = { it.id }) { workout ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (workout.type == WorkoutType.STRENGTH) {
                                viewModel.selectWorkout(workout.id)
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
                                Text(
                                    text = workout.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${workout.date} • ${workout.type.displayName} • ${workout.durationMinutes} min • ${workout.caloriesBurned} kcal",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (workout.avgHeartRate != null || workout.maxHeartRate != null) {
                                Text(
                                    text = "FC moy: ${workout.avgHeartRate ?: "--"} bpm • FC max: ${workout.maxHeartRate ?: "--"} bpm (${workout.source})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralError
                                )
                            }
                            if (workout.notes.isNotBlank()) {
                                Text(
                                    text = workout.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (workout.type == WorkoutType.STRENGTH) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Appuyez pour ouvrir la surcharge progressive →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkySecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.deleteWorkout(workout.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Supprimer séance")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var selectedType by remember { mutableStateOf(WorkoutType.STRENGTH) }
        var title by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("45") }
        var calories by remember { mutableStateOf("350") }
        var avgHr by remember { mutableStateOf(state.bleState.currentBpm?.toString().orEmpty()) }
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
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun ProgressiveOverloadCard(
    workout: WorkoutSession,
    sets: List<com.fitbandtracker.app.domain.model.StrengthSet>,
    previousPerformance: com.fitbandtracker.app.domain.model.ExercisePreviousPerformance?,
    knownExercises: List<String>,
    onExerciseChanged: (String) -> Unit,
    onAddSet: (String, Int, Double, Int) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onClose: () -> Unit
) {
    var exerciseName by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("60") }
    var repsText by remember { mutableStateOf("10") }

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
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClose) { Text("Fermer") }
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

            // Automatic display of previous session loads & reps!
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
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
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
