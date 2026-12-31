package com.fitbandtracker.app.ui.workouts

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.data.ble.BleHeartRateManager
import com.fitbandtracker.app.domain.model.BleHeartRateState
import com.fitbandtracker.app.domain.model.ExercisePreviousPerformance
import com.fitbandtracker.app.domain.model.StrengthSet
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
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
    val previousPerformance: ExercisePreviousPerformance? = null,
    val knownExercises: List<String> = emptyList(),
    val bleState: BleHeartRateState = BleHeartRateState(),
    val discoveredBleDevices: List<Pair<String, String>> = emptyList(),
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val workoutRepository: WorkoutRepository,
    private val bleHeartRateManager: BleHeartRateManager,
    private val waterReminderScheduler: WaterReminderScheduler
) : ViewModel() {

    private val selectedWorkoutId = MutableStateFlow<Long?>(null)
    private val previousPerformance = MutableStateFlow<ExercisePreviousPerformance?>(null)
    private val knownExercises = MutableStateFlow<List<String>>(emptyList())
    private val feedbackMessage = MutableStateFlow<String?>(null)

    private val selectedSetsFlow = selectedWorkoutId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else workoutRepository.observeSetsForWorkout(id)
    }

    private val bleBundleFlow = combine(
        bleHeartRateManager.state,
        bleHeartRateManager.discoveredDevices
    ) { state, devices -> state to devices }

    private val workoutBundleFlow = combine(
        workoutRepository.observeAllWorkouts(),
        selectedWorkoutId,
        selectedSetsFlow,
        previousPerformance,
        knownExercises
    ) { workouts, selId, sets, prevPerf, exercises ->
        WorkoutBundle(workouts, selId, sets, prevPerf, exercises)
    }

    val uiState: StateFlow<WorkoutsUiState> = combine(
        workoutBundleFlow,
        bleBundleFlow,
        feedbackMessage
    ) { w, (ble, devices), msg ->
        WorkoutsUiState(
            workouts = w.workouts,
            selectedWorkoutId = w.selectedId,
            selectedWorkoutSets = w.sets,
            previousPerformance = w.prevPerf,
            knownExercises = w.exercises,
            bleState = ble,
            discoveredBleDevices = devices,
            feedbackMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkoutsUiState()
    )

    init {
        refreshKnownExercises()
    }

    private fun refreshKnownExercises() {
        viewModelScope.launch {
            knownExercises.value = workoutRepository.getDistinctExerciseNames()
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
            val today = DateUtils.todayIso()
            val resolvedTitle = title.ifBlank { type.displayName }
            val resolvedAvgHr = avgHr ?: bleHeartRateManager.state.value.currentBpm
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
            // Schedule smart post-workout hydration bonus reminder (+15 min)
            waterReminderScheduler.schedulePostWorkoutBonusReminder(resolvedTitle, delayMinutes = 15L)
            feedbackMessage.value = "Séance « $resolvedTitle » enregistrée (+bonus hydratation activé)"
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
}
