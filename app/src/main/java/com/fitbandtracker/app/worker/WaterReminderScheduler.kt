package com.fitbandtracker.app.worker

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WaterReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val PERIODIC_WATER_WORK_NAME = "fitband_periodic_water_reminders"
        private const val POST_WORKOUT_WATER_WORK_NAME = "fitband_post_workout_water_bonus"
    }

    fun schedulePeriodicReminders(enabled: Boolean, intervalMinutes: Int) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(PERIODIC_WATER_WORK_NAME)
            return
        }

        val safeInterval = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(safeInterval, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WATER_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun schedulePostWorkoutBonusReminder(workoutTitle: String, delayMinutes: Long = 15L) {
        val workManager = WorkManager.getInstance(context)
        val inputData = Data.Builder()
            .putBoolean(WaterReminderWorker.KEY_IS_POST_WORKOUT, true)
            .putString(WaterReminderWorker.KEY_WORKOUT_TITLE, workoutTitle)
            .build()

        val request = OneTimeWorkRequestBuilder<WaterReminderWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(inputData)
            .build()

        workManager.enqueueUniqueWork(
            POST_WORKOUT_WATER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
