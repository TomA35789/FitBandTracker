package com.fitbandtracker.app.ui.dashboard

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.data.ble.BleHeartRateManager
import com.fitbandtracker.app.data.health.HealthConnectAvailability
import com.fitbandtracker.app.data.health.HealthConnectManager
import com.fitbandtracker.app.domain.model.AdaptiveHydrationStatus
import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.BleHeartRateState
import com.fitbandtracker.app.domain.model.DailyTrendPoint
import com.fitbandtracker.app.domain.model.DynamicCalorieBudget
import com.fitbandtracker.app.domain.model.RecoveryScore
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.repository.BiometricRepository
import com.fitbandtracker.app.domain.repository.HydrationRepository
import com.fitbandtracker.app.domain.repository.NutritionRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.CalculateAdaptiveHydrationUseCase
import com.fitbandtracker.app.domain.usecase.CalculateDynamicCalorieBudgetUseCase
import com.fitbandtracker.app.domain.usecase.CalculateRecoveryScoreUseCase
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.domain.usecase.SyncBand10ProUseCase
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

data class DashboardUiState(
    val todayDate: String = DateUtils.todayIso(),
    val settings: UserSettings = UserSettings(),
    val todayBiometrics: BiometricSnapshot? = null,
    val calorieBudget: DynamicCalorieBudget = DynamicCalorieBudget(1750, 0, 1750, 1500, 0, 1500, 10500, 0, 1500, 10500),
    val recoveryScore: RecoveryScore = RecoveryScore(0, "En attente", "", null, 0.0),
    val hydrationStatus: AdaptiveHydrationStatus = AdaptiveHydrationStatus(0, 2200, 0, 2200, 2200, 0f, false),
    val selectedTrendDays: Int = 7,
    val trendPoints: List<DailyTrendPoint> = emptyList(),
    val bleState: BleHeartRateState = BleHeartRateState(),
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val isMiFitnessInstalled: Boolean = false,
    val hasHealthPermissions: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nutritionRepository: NutritionRepository,
    private val hydrationRepository: HydrationRepository,
    private val workoutRepository: WorkoutRepository,
    private val biometricRepository: BiometricRepository,
    private val settingsRepository: SettingsRepository,
    private val healthConnectManager: HealthConnectManager,
    private val bleHeartRateManager: BleHeartRateManager,
    private val calculateDynamicCalorieBudget: CalculateDynamicCalorieBudgetUseCase,
    private val calculateRecoveryScore: CalculateRecoveryScoreUseCase,
    private val calculateAdaptiveHydration: CalculateAdaptiveHydrationUseCase,
    private val syncBand10ProUseCase: SyncBand10ProUseCase
) : ViewModel() {

    private val today = DateUtils.todayIso()
    private val start30 = DateUtils.daysAgoIso(29, today)

    private val selectedTrendDays = MutableStateFlow(7)
    private val isSyncing = MutableStateFlow(false)
    private val syncMessage = MutableStateFlow<String?>(null)
    private val hasHealthPermissions = MutableStateFlow(false)

    val requiredHealthPermissions: Set<String>
        get() = healthConnectManager.requiredPermissions

    private val coreDataFlow = combine(
        settingsRepository.observeSettings(),
        nutritionRepository.observeFoodEntriesInRange(start30, today),
        hydrationRepository.observeWaterLogsInRange(start30, today),
        workoutRepository.observeWorkoutsInRange(start30, today),
        biometricRepository.observeSnapshotsInRange(start30, today)
    ) { settings, foods30, waters30, workouts30, bios30 ->
        CoreBundle(settings, foods30, waters30, workouts30, bios30)
    }

    private val metaFlow = combine(
        selectedTrendDays,
        bleHeartRateManager.state,
        hasHealthPermissions,
        isSyncing,
        syncMessage
    ) { days, ble, hasPerms, syncing, msg ->
        MetaBundle(days, ble, hasPerms, syncing, msg)
    }

    val uiState: StateFlow<DashboardUiState> = combine(coreDataFlow, metaFlow) { core, meta ->
        val todayBio = core.bios30.find { it.date == today }
        val todayWorkouts = core.workouts30.filter { it.date == today }
        val todayWater = core.waters30.filter { it.date == today }.sumOf { it.amountMl }

        val budget = calculateDynamicCalorieBudget(
            settings = core.settings,
            todayDate = today,
            weekFoodEntries = core.foods30,
            weekSnapshots = core.bios30,
            weekWorkouts = core.workouts30
        )

        val recovery = calculateRecoveryScore(
            snapshot = todayBio,
            settings = core.settings
        )

        val hydration = calculateAdaptiveHydration(
            consumedMl = todayWater,
            todayWorkouts = todayWorkouts,
            settings = core.settings
        )

        val foodByDate = core.foods30.groupBy { it.date }
        val waterByDate = core.waters30.groupBy { it.date }
        val workoutsByDate = core.workouts30.groupBy { it.date }
        val bioByDate = core.bios30.associateBy { it.date }

        val trendDates = DateUtils.dateSequence(days = meta.days, endDateIso = today)
        val trendPoints = trendDates.map { date ->
            val bio = bioByDate[date]
            val wKcal = workoutsByDate[date].orEmpty().sumOf { it.caloriesBurned }
            val active = max(bio?.activeCalories ?: 0, wKcal)
            val burned = if (bio != null && bio.totalCalories > core.settings.bmrCalories) {
                bio.totalCalories
            } else {
                core.settings.bmrCalories + active
            }
            DailyTrendPoint(
                date = date,
                label = DateUtils.shortLabel(date),
                caloriesConsumed = foodByDate[date].orEmpty().sumOf { it.calories }.roundToInt(),
                caloriesBurned = burned,
                steps = bio?.steps ?: 0,
                waterMl = waterByDate[date].orEmpty().sumOf { it.amountMl },
                restingHeartRate = bio?.restingHeartRate
            )
        }

        DashboardUiState(
            todayDate = today,
            settings = core.settings,
            todayBiometrics = todayBio,
            calorieBudget = budget,
            recoveryScore = recovery,
            hydrationStatus = hydration,
            selectedTrendDays = meta.days,
            trendPoints = trendPoints,
            bleState = meta.ble,
            healthConnectAvailability = healthConnectManager.checkAvailability(),
            isMiFitnessInstalled = healthConnectManager.isMiFitnessInstalled(),
            hasHealthPermissions = meta.hasPerms,
            isSyncing = meta.syncing,
            syncStatusMessage = meta.msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            healthConnectAvailability = healthConnectManager.checkAvailability(),
            isMiFitnessInstalled = healthConnectManager.isMiFitnessInstalled()
        )
    )

    init {
        refreshHealthPermissionStatus(autoSyncIfGranted = true)
    }

    fun selectTrendDays(days: Int) {
        selectedTrendDays.value = days
    }

    fun refreshHealthPermissionStatus(autoSyncIfGranted: Boolean = false) {
        viewModelScope.launch {
            val granted = healthConnectManager.hasAnyPermission()
            hasHealthPermissions.value = granted
            if (granted && autoSyncIfGranted) {
                syncBand10Pro()
            }
        }
    }

    fun onHealthPermissionsResult(granted: Set<String>) {
        val anyGranted = requiredHealthPermissions.any { it in granted }
        hasHealthPermissions.value = anyGranted
        if (anyGranted) {
            syncBand10Pro()
        } else {
            syncMessage.value = "Autorisez Health Connect pour lire vos données Mi Fitness."
        }
    }

    fun syncBand10Pro() {
        viewModelScope.launch {
            isSyncing.value = true
            syncMessage.value = null
            val result = syncBand10ProUseCase(days = 7)
            result.onSuccess { summary ->
                val todaySnap = biometricRepository.getSnapshotForDate(today)
                val hasData = (todaySnap?.steps ?: 0) > 0 ||
                    todaySnap?.avgHeartRate != null ||
                    (todaySnap?.activeCalories ?: 0) > 0
                syncMessage.value = if (hasData) {
                    "✓ Mi Fitness synchronisé (${todaySnap?.steps ?: 0} pas • FC ${todaySnap?.avgHeartRate ?: "--"} bpm • +${summary.newWorkoutsCount} séance)"
                } else {
                    "Health Connect lié, mais 0 donnée Mi Fitness aujourd'hui : ouvrez Mi Fitness → Profil → Données tierces → Health Connect."
                }
                runCatching { FitBandGlanceWidget().updateAll(context) }
            }.onFailure { error ->
                syncMessage.value = error.localizedMessage ?: "Échec de synchronisation Mi Fitness / Health Connect"
            }
            isSyncing.value = false
        }
    }

    fun createMiFitnessIntent(): Intent? = healthConnectManager.createMiFitnessLaunchIntent()

    fun createHealthConnectSettingsIntent(): Intent = healthConnectManager.createHealthConnectSettingsIntent()

    fun quickAddWater(amountMl: Int = 250) {
        viewModelScope.launch {
            hydrationRepository.addWater(today, amountMl)
            runCatching { FitBandGlanceWidget().updateAll(context) }
        }
    }

    private data class CoreBundle(
        val settings: UserSettings,
        val foods30: List<com.fitbandtracker.app.domain.model.FoodEntry>,
        val waters30: List<com.fitbandtracker.app.domain.model.WaterLog>,
        val workouts30: List<com.fitbandtracker.app.domain.model.WorkoutSession>,
        val bios30: List<BiometricSnapshot>
    )

    private data class MetaBundle(
        val days: Int,
        val ble: BleHeartRateState,
        val hasPerms: Boolean,
        val syncing: Boolean,
        val msg: String?
    )
}
