package com.fitbandtracker.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fitbandtracker.app.domain.repository.HydrationRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.CalculateAdaptiveHydrationUseCase
import com.fitbandtracker.app.domain.usecase.DateUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalTime

@HiltWorker
class WaterReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val settingsRepository: SettingsRepository,
    private val hydrationRepository: HydrationRepository,
    private val workoutRepository: WorkoutRepository,
    private val calculateAdaptiveHydration: CalculateAdaptiveHydrationUseCase
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val KEY_IS_POST_WORKOUT = "is_post_workout"
        const val KEY_WORKOUT_TITLE = "workout_title"
    }

    override suspend fun doWork(): Result {
        val settings = settingsRepository.getSettings()
        val isPostWorkout = inputData.getBoolean(KEY_IS_POST_WORKOUT, false)
        val workoutTitle = inputData.getString(KEY_WORKOUT_TITLE)

        if (!settings.waterRemindersEnabled && !isPostWorkout) {
            return Result.success()
        }

        val currentHour = LocalTime.now().hour
        if (isInsideQuietHours(currentHour, settings.quietHoursStartHour, settings.quietHoursEndHour)) {
            return Result.success()
        }

        val today = DateUtils.todayIso()
        val consumedMl = hydrationRepository.getTotalWaterForDate(today)
        val todayWorkouts = workoutRepository.getWorkoutsForDate(today)
        val hydrationStatus = calculateAdaptiveHydration(consumedMl, todayWorkouts, settings)

        // Smart suspension: do not notify if adaptive goal is already reached (unless explicit post-workout bonus)
        if (hydrationStatus.isGoalReached && !isPostWorkout) {
            NotificationHelper.cancelWaterNotification(applicationContext)
            return Result.success()
        }

        NotificationHelper.showWaterReminderNotification(
            context = applicationContext,
            consumedMl = hydrationStatus.consumedMl,
            targetMl = hydrationStatus.totalTargetMl,
            isPostWorkoutBonus = isPostWorkout,
            workoutTitle = workoutTitle
        )
        return Result.success()
    }

    internal fun isInsideQuietHours(currentHour: Int, quietStart: Int, quietEnd: Int): Boolean {
        if (quietStart == quietEnd) return false
        return if (quietStart > quietEnd) {
            // Spans midnight (e.g., 22:00 -> 07:00)
            currentHour >= quietStart || currentHour < quietEnd
        } else {
            currentHour in quietStart until quietEnd
        }
    }
}
