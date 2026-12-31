package com.fitbandtracker.app.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.fitbandtracker.app.domain.repository.HydrationRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.CalculateAdaptiveHydrationUseCase
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WaterActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var hydrationRepository: HydrationRepository

    @Inject
    lateinit var workoutRepository: WorkoutRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var calculateAdaptiveHydration: CalculateAdaptiveHydrationUseCase

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationHelper.ACTION_ADD_WATER) return
        val amountMl = intent.getIntExtra(NotificationHelper.EXTRA_WATER_AMOUNT_ML, 250)
        if (amountMl <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val today = DateUtils.todayIso()
                hydrationRepository.addWater(today, amountMl)

                val totalToday = hydrationRepository.getTotalWaterForDate(today)
                val workouts = workoutRepository.getWorkoutsForDate(today)
                val settings = settingsRepository.getSettings()
                val status = calculateAdaptiveHydration(totalToday, workouts, settings)

                if (status.isGoalReached) {
                    NotificationHelper.cancelWaterNotification(context)
                } else {
                    NotificationHelper.showWaterReminderNotification(
                        context = context,
                        consumedMl = status.consumedMl,
                        targetMl = status.totalTargetMl,
                        isPostWorkoutBonus = false
                    )
                }

                runCatching {
                    FitBandGlanceWidget().updateAll(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
