package com.fitbandtracker.app.ui.workouts

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.data.ble.BleHeartRateManager
import com.fitbandtracker.app.data.repository.ExerciseCatalogRepository
import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.BleHeartRateState
import com.fitbandtracker.app.domain.model.ExerciseCatalogItem
import com.fitbandtracker.app.domain.model.ExercisePreviousPerformance
import com.fitbandtracker.app.domain.model.MuscleGroup
import com.fitbandtracker.app.domain.model.StrengthSet
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import com.fitbandtracker.app.domain.repository.BiometricRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import com.fitbandtracker.app.worker.WaterReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkoutsUiState(
    val workouts: List<WorkoutSession> = emptyList(),
    val selectedWorkoutId: Long? = null,
    val selectedWorkoutSets: List<StrengthSet> = emptyList(),
    val sessionPrimaryMuscles: Set<MuscleGroup> = emptySet(),
    val sessionSecondaryMuscles: Set<MuscleGroup> = emptySet(),
    val previousPerformance: ExercisePreviousPerformance? = null,
    val knownExercises: List<String> = emptyList(),
    val todayBiometrics: BiometricSnapshot? = null,
    val bleState: BleHeartRateState = BleHeartRateState(),
    val discoveredBleDevices: List<Pair<String, String>> = emptyList(),
    // Exercise API & Muscle Diagram tab state
    val selectedMuscleFilter: MuscleGroup? = null,
    val exerciseSearchQuery: String = "",
    val catalogExercises: List<ExerciseCatalogItem> = emptyList(),
    val selectedCatalogExercise: ExerciseCatalogItem? = null,
    val isLoadingExercises: Boolean = false,
    val prefillExerciseName: String = "",
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutRepository: WorkoutRepository,
    private val biometricRepository: BiometricRepository,
    private val exerciseCatalogRepository: ExerciseCatalogRepository,
    private val bleHeartRateManager: BleHeartRateManager,
    private val waterReminderScheduler: WaterReminderScheduler
) : ViewModel() {

    private val today = DateUtils.todayIso()
    private val selectedWorkoutId = MutableStateFlow<Long?>(null)
    private val previousPerformance = MutableStateFlow<ExercisePreviousPerformance?>(null)
    private val knownExercises = MutableStateFlow<List<String>>(emptyList())
    private val feedbackMessage = MutableStateFlow<String?>(null)
    private val prefillExerciseName = MutableStateFlow("")

    private val selectedMuscleFilter = MutableStateFlow<MuscleGroup?>(null)
    private val exerciseSearchQuery = MutableStateFlow("")
    private val catalogExercises = MutableStateFlow<List<ExerciseCatalogItem>>(
        exerciseCatalogRepository.builtInFrenchExercises
    )
    private val selectedCatalogExercise = MutableStateFlow<ExerciseCatalogItem?>(
        exerciseCatalogRepository.builtInFrenchExercises.firstOrNull()
    )
    private val isLoadingExercises = MutableStateFlow(false)

    private val selectedSetsFlow = selectedWorkoutId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else workoutRepository.observeSetsForWorkout(id)
    }

    private val bleAndBioFlow = combine(
        bleHeartRateManager.state,
        bleHeartRateManager.discoveredDevices,
        biometricRepository.observeSnapshotForDate(today)
    ) { ble, devices, bio -> Triple(ble, devices, bio) }

    private val workoutBundleFlow = combine(
        workoutRepository.observeAllWorkouts(),
        selectedWorkoutId,
        selectedSetsFlow,
        previousPerformance,
        knownExercises
    ) { workouts, selId, sets, prevPerf, exercises ->
        WorkoutBundle(workouts, selId, sets, prevPerf, exercises)
    }

    private val catalogBundleFlow = combine(
        selectedMuscleFilter,
        exerciseSearchQuery,
        catalogExercises,
        selectedCatalogExercise,
        isLoadingExercises
    ) { filter, query, list, selected, loading ->
        CatalogBundle(filter, query, list, selected, loading)
    }

    val uiState: StateFlow<WorkoutsUiState> = combine(
        workoutBundleFlow,
        bleAndBioFlow,
        catalogBundleFlow,
        prefillExerciseName,
        feedbackMessage
    ) { w, (ble, devices, bio), cat, prefill, msg ->
        // Compute active session muscle heatmap from logged strength sets
        val sessionPrimary = mutableSetOf<MuscleGroup>()
        val sessionSecondary = mutableSetOf<MuscleGroup>()
        w.sets.map { it.exerciseName }.distinct().forEach { exName ->
            val (p, s) = exerciseCatalogRepository.inferMusclesForExerciseName(exName)
            sessionPrimary.addAll(p)
            sessionSecondary.addAll(s)
        }

        val filteredCatalog = if (cat.query.isBlank()) {
            cat.exercises
        } else {
            val q = cat.query.trim().lowercase()
            cat.exercises.filter {
                it.name.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.primaryMuscles.any { m -> m.displayName.lowercase().contains(q) }
            }
        }

        WorkoutsUiState(
            workouts = w.workouts,
            selectedWorkoutId = w.selectedId,
            selectedWorkoutSets = w.sets,
            sessionPrimaryMuscles = sessionPrimary,
            sessionSecondaryMuscles = sessionSecondary - sessionPrimary,
            previousPerformance = w.prevPerf,
            knownExercises = w.exercises,
            todayBiometrics = bio,
            bleState = ble,
            discoveredBleDevices = devices,
            selectedMuscleFilter = cat.filter,
            exerciseSearchQuery = cat.query,
            catalogExercises = filteredCatalog,
            selectedCatalogExercise = cat.selected,
            isLoadingExercises = cat.loading,
            prefillExerciseName = prefill,
            feedbackMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutsUiState(
            catalogExercises = exerciseCatalogRepository.builtInFrenchExercises,
            selectedCatalogExercise = exerciseCatalogRepository.builtInFrenchExercises.firstOrNull()
        )
    )

    init {
        refreshKnownExercises()
        loadCatalogExercises(null)
    }

    private fun refreshKnownExercises() {
        viewModelScope.launch {
            knownExercises.value = workoutRepository.getDistinctExerciseNames()
        }
    }

    fun selectMuscleFilter(muscle: MuscleGroup?) {
        selectedMuscleFilter.value = muscle
        loadCatalogExercises(muscle)
    }

    fun updateExerciseSearchQuery(query: String) {
        exerciseSearchQuery.value = query
    }

    fun selectCatalogExercise(item: ExerciseCatalogItem) {
        selectedCatalogExercise.value = item
    }

    private fun loadCatalogExercises(muscle: MuscleGroup?) {
        viewModelScope.launch {
            isLoadingExercises.value = true
            val list = exerciseCatalogRepository.getExercises(muscle)
            catalogExercises.value = list
            if (selectedCatalogExercise.value == null ||
                (muscle != null && muscle !in selectedCatalogExercise.value!!.primaryMuscles)
            ) {
                selectedCatalogExercise.value = list.firstOrNull()
            }
            isLoadingExercises.value = false
        }
    }

    /**
     * Adds an exercise picked from the wger API / Muscle Diagram straight into today's strength workout
     * (creating one automatically if none is currently selected).
     */
    fun addCatalogExerciseToWorkout(exercise: ExerciseCatalogItem) {
        viewModelScope.launch {
            var workoutId = selectedWorkoutId.value
            val currentWorkouts = uiState.value.workouts
            if (workoutId == null || currentWorkouts.none { it.id == workoutId }) {
                val existingTodayStrength = currentWorkouts.firstOrNull {
                    it.date == today && it.type == WorkoutType.STRENGTH
                }
                workoutId = existingTodayStrength?.id ?: workoutRepository.insertWorkout(
                    WorkoutSession(
                        date = today,
                        type = WorkoutType.STRENGTH,
                        title = "Séance Musculation (${exercise.category})",
                        durationMinutes = 45,
                        caloriesBurned = 300,
                        avgHeartRate = bleHeartRateManager.state.value.currentBpm
                            ?: uiState.value.todayBiometrics?.avgHeartRate,
                        source = "MANUAL"
                    )
                )
            }
            selectedWorkoutId.value = workoutId
            prefillExerciseName.value = exercise.name
            loadPreviousPerformanceForExercise(exercise.name, today)
            feedbackMessage.value = "✓ « ${exercise.name} » prêt dans votre séance (surcharge progressive chargée)"
        }
    }

    fun startBleScan() = bleHeartRateManager.startScan()
    fun stopBleScan() = bleHeartRateManager.stopScan()
    fun connectBleDevice(address: String) = bleHeartRateManager.connectToAddress(address)
    fun disconnectBle() = bleHeartRateManager.disconnect()

    fun selectWorkout(workoutId: Long?) {
        selectedWorkoutId.value = workoutId
        previousPerformance.value = null
    }

    fun createWorkout(
        type: WorkoutType,
        title: String,
        durationMinutes: Int,
        caloriesBurned: Int,
        avgHr: Int?,
        maxHr: Int?,
        notes: String
    ) {
        viewModelScope.launch {
            val resolvedTitle = title.ifBlank { type.displayName }
            val resolvedAvgHr = avgHr
                ?: bleHeartRateManager.state.value.currentBpm
                ?: uiState.value.todayBiometrics?.avgHeartRate
            val now = System.currentTimeMillis()
            val start = now - durationMinutes * 60_000L

            val id = workoutRepository.insertWorkout(
                WorkoutSession(
                    date = today,
                    type = type,
                    title = resolvedTitle,
                    durationMinutes = durationMinutes.coerceAtLeast(1),
                    caloriesBurned = caloriesBurned.coerceAtLeast(0),
                    avgHeartRate = resolvedAvgHr,
                    maxHeartRate = maxHr ?: resolvedAvgHr,
                    notes = notes.trim(),
                    source = "MANUAL",
                    startTimeMillis = start,
                    endTimeMillis = now
                )
            )
            if (type == WorkoutType.STRENGTH) {
                selectedWorkoutId.value = id
            }
            waterReminderScheduler.schedulePostWorkoutBonusReminder(resolvedTitle, delayMinutes = 15L)
            feedbackMessage.value = "✓ Séance « $resolvedTitle » enregistrée (+bonus hydratation activé)"
            runCatching { FitBandGlanceWidget().updateAll(context) }
        }
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch {
            if (selectedWorkoutId.value == id) {
                selectedWorkoutId.value = null
            }
            workoutRepository.deleteWorkout(id)
            runCatching { FitBandGlanceWidget().updateAll(context) }
        }
    }

    fun loadPreviousPerformanceForExercise(exerciseName: String, workoutDate: String) {
        val clean = exerciseName.trim()
        if (clean.length < 2) {
            previousPerformance.value = null
            return
        }
        viewModelScope.launch {
            val sets = workoutRepository.getPreviousSessionSetsForExercise(clean, workoutDate)
            previousPerformance.value = if (sets.isNotEmpty()) {
                ExercisePreviousPerformance(
                    exerciseName = sets.first().exerciseName,
                    previousDate = sets.first().date,
                    sets = sets
                )
            } else {
                null
            }
        }
    }

    fun addStrengthSet(
        workoutId: Long,
        workoutDate: String,
        exerciseName: String,
        setNumber: Int,
        weightKg: Double,
        reps: Int
    ) {
        if (exerciseName.isBlank()) return
        viewModelScope.launch {
            workoutRepository.addStrengthSet(
                StrengthSet(
                    workoutId = workoutId,
                    date = workoutDate,
                    exerciseName = exerciseName.trim(),
                    setNumber = setNumber.coerceAtLeast(1),
                    weightKg = weightKg.coerceAtLeast(0.0),
                    reps = reps.coerceAtLeast(1)
                )
            )
            refreshKnownExercises()
            loadPreviousPerformanceForExercise(exerciseName.trim(), workoutDate)
        }
    }

    fun deleteStrengthSet(id: Long) {
        viewModelScope.launch {
            workoutRepository.deleteStrengthSet(id)
        }
    }

    private data class WorkoutBundle(
        val workouts: List<WorkoutSession>,
        val selectedId: Long?,
        val sets: List<StrengthSet>,
        val prevPerf: ExercisePreviousPerformance?,
        val exercises: List<String>
    )

    private data class CatalogBundle(
        val filter: MuscleGroup?,
        val query: String,
        val exercises: List<ExerciseCatalogItem>,
        val selected: ExerciseCatalogItem?,
        val loading: Boolean
    )
}
