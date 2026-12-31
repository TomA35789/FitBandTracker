package com.fitbandtracker.app.ui.hydration

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.domain.model.AdaptiveHydrationStatus
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.model.WaterLog
import com.fitbandtracker.app.domain.repository.HydrationRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.CalculateAdaptiveHydrationUseCase
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import com.fitbandtracker.app.worker.NotificationHelper
import com.fitbandtracker.app.worker.WaterReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HydrationUiState(
    val todayDate: String = DateUtils.todayIso(),
    val status: AdaptiveHydrationStatus = AdaptiveHydrationStatus(0, 2200, 0, 2200, 2200, 0f, false),
    val logs: List<WaterLog> = emptyList(),
    val settings: UserSettings = UserSettings()
)

@HiltViewModel
class HydrationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val hydrationRepository: HydrationRepository,
    private val workoutRepository: WorkoutRepository,
    private val settingsRepository: SettingsRepository,
    private val calculateAdaptiveHydration: CalculateAdaptiveHydrationUseCase,
    private val waterReminderScheduler: WaterReminderScheduler
) : ViewModel() {

    private val today = DateUtils.todayIso()

    val uiState: StateFlow<HydrationUiState> = combine(
        hydrationRepository.observeWaterLogsForDate(today),
        workoutRepository.observeWorkoutsForDate(today),
        settingsRepository.observeSettings()
    ) { logs, workouts, settings ->
        val consumed = logs.sumOf { it.amountMl }
        val status = calculateAdaptiveHydration(consumed, workouts, settings)
        HydrationUiState(
            todayDate = today,
            status = status,
            logs = logs,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HydrationUiState()
    )

    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            hydrationRepository.addWater(today, amountMl)
            runCatching { FitBandGlanceWidget().updateAll(context) }
        }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch {
            hydrationRepository.deleteWaterLog(id)
            runCatching { FitBandGlanceWidget().updateAll(context) }
        }
    }

    fun restoreLog(amountMl: Int) {
        viewModelScope.launch {
            hydrationRepository.addWater(today, amountMl)
            runCatching { FitBandGlanceWidget().updateAll(context) }
        }
    }

    fun updateReminderSettings(
        enabled: Boolean,
        intervalMinutes: Int,
        quietStart: Int,
        quietEnd: Int
    ) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            val updated = current.copy(
                waterRemindersEnabled = enabled,
                reminderIntervalMinutes = intervalMinutes.coerceIn(15, 240),
                quietHoursStartHour = quietStart.coerceIn(0, 23),
                quietHoursEndHour = quietEnd.coerceIn(0, 23)
            )
            settingsRepository.saveSettings(updated)
            waterReminderScheduler.schedulePeriodicReminders(
                enabled = updated.waterRemindersEnabled,
                intervalMinutes = updated.reminderIntervalMinutes
            )
        }
    }

    fun sendTestInteractiveNotification() {
        val st = uiState.value.status
        NotificationHelper.showWaterReminderNotification(
            context = context,
            consumedMl = st.consumedMl,
            targetMl = st.totalTargetMl,
            isPostWorkoutBonus = false
        )
    }
}
