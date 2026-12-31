package com.fitbandtracker.app.ui.dashboard

import android.content.Context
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
import com.fitbandtracker.app.ui.components.TrendMetric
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
    val recoveryScore: RecoveryScore = RecoveryScore(0, "En attente", "Synchronisez Mi Fitness pour votre score.", null, 0.0),
    val hydrationStatus: AdaptiveHydrationStatus = AdaptiveHydrationStatus(0, 2200, 0, 2200, 2200, 0f, false),
    val showWeeklyCalorieMode: Boolean = false,
    val selectedTrendDays: Int = 7,
    val selectedTrendMetric: TrendMetric = TrendMetric.CALORIES,
    val trendPoints: List<DailyTrendPoint> = emptyList(),
    val bleState: BleHeartRateState = BleHeartRateState(),
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val hasHealthPermissions: Boolean = false,
    val isSyncing: Boolean = false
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

    private val showWeeklyCalorieMode = MutableStateFlow(false)
    private val selectedTrendDays = MutableStateFlow(7)
    private val selectedTrendMetric = MutableStateFlow(TrendMetric.CALORIES)
    private val isSyncing = MutableStateFlow(false)
    private val hasHealthPermissions = MutableStateFlow(false)

    private var lastAutoSyncMillis = 0L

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

    private val uiControlFlow = combine(
        showWeeklyCalorieMode,
        selectedTrendDays,
        selectedTrendMetric,
        hasHealthPermissions,
        isSyncing
    ) { weeklyMode, days, metric, hasPerms, syncing ->
        ControlBundle(weeklyMode, days, metric, hasPerms, syncing)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        coreDataFlow,
        uiControlFlow,
        bleHeartRateManager.state
    ) { core, ctrl, ble ->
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

        val trendDates = DateUtils.dateSequence(days = ctrl.days, endDateIso = today)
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
                restingHeartRate = bio?.restingHeartRate,
                avgHeartRate = bio?.avgHeartRate ?: bio?.latestHeartRateBpm
            )
        }

        DashboardUiState(
            todayDate = today,
            settings = core.settings,
            todayBiometrics = todayBio,
            calorieBudget = budget,
            recoveryScore = recovery,
            hydrationStatus = hydration,
            showWeeklyCalorieMode = ctrl.weeklyMode,
            selectedTrendDays = ctrl.days,
            selectedTrendMetric = ctrl.metric,
            trendPoints = trendPoints,
            bleState = ble,
            healthConnectAvailability = healthConnectManager.checkAvailability(),
            hasHealthPermissions = ctrl.hasPerms,
            isSyncing = ctrl.syncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            healthConnectAvailability = healthConnectManager.checkAvailability()
        )
    )

    fun setWeeklyCalorieMode(weekly: Boolean) {
        showWeeklyCalorieMode.value = weekly
    }

    fun selectTrendDays(days: Int) {
        selectedTrendDays.value = days
    }

    fun selectTrendMetric(metric: TrendMetric) {
        selectedTrendMetric.value = metric
    }

    /**
     * Triggered automatically on ON_RESUME so fresh 5-minute Heart Rate batches synced
     * by Mi Fitness appear immediately when returning to FitBandTracker.
     */
    fun onScreenResumed() {
        viewModelScope.launch {
            val granted = healthConnectManager.hasAnyPermission()
            hasHealthPermissions.value = granted
            val now = System.currentTimeMillis()
            if (granted && !isSyncing.value && (now - lastAutoSyncMillis) > 15_000L) {
                syncBand10Pro(silent = true)
            }
        }
    }

    fun onHealthPermissionsResult(granted: Set<String>) {
        val anyGranted = requiredHealthPermissions.any { it in granted }
        hasHealthPermissions.value = anyGranted
        if (anyGranted) {
            syncBand10Pro(silent = false)
        }
    }

    fun syncBand10Pro(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) isSyncing.value = true
            lastAutoSyncMillis = System.currentTimeMillis()
            syncBand10ProUseCase(days = 7)
            runCatching { FitBandGlanceWidget().updateAll(context) }
            isSyncing.value = false
        }
    }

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

    private data class ControlBundle(
        val weeklyMode: Boolean,
        val days: Int,
        val metric: TrendMetric,
        val hasPerms: Boolean,
        val syncing: Boolean
    )
}
