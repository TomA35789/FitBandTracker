package com.fitbandtracker.app.domain.usecase

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.fitbandtracker.app.data.health.HealthConnectManager
import com.fitbandtracker.app.domain.repository.BiometricRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import com.fitbandtracker.app.worker.WaterReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class SyncSummary(
    val syncedDays: Int,
    val newWorkoutsCount: Int,
    val heartRateSamples24h: Int = 0,
    val latestHeartRateBpm: Int? = null
)

class SyncBand10ProUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val healthConnectManager: HealthConnectManager,
    private val biometricRepository: BiometricRepository,
    private val workoutRepository: WorkoutRepository,
    private val waterReminderScheduler: WaterReminderScheduler
) {
    suspend operator fun invoke(days: Long = 7): Result<SyncSummary> {
        val payloadResult = healthConnectManager.readRecentDays(days = days)
        return payloadResult.map { payload ->
            payload.snapshots.forEach { snapshot ->
                biometricRepository.saveSnapshot(snapshot)
            }

            var newWorkouts = 0
            val today = DateUtils.todayIso()
            var latestTodayWorkoutTitle: String? = null

            payload.workouts.forEach { workout ->
                val inserted = workoutRepository.upsertHealthConnectWorkout(workout)
                if (inserted) {
                    newWorkouts++
                    if (workout.date == today) {
                        latestTodayWorkoutTitle = workout.title
                    }
                }
            }

            if (latestTodayWorkoutTitle != null) {
                waterReminderScheduler.schedulePostWorkoutBonusReminder(
                    workoutTitle = latestTodayWorkoutTitle!!
                )
            }

            runCatching { FitBandGlanceWidget().updateAll(context) }

            SyncSummary(
                syncedDays = payload.snapshots.size,
                newWorkoutsCount = newWorkouts,
                heartRateSamples24h = payload.heartRateSamples24h,
                latestHeartRateBpm = payload.latestHeartRateBpm
            )
        }
    }
}
