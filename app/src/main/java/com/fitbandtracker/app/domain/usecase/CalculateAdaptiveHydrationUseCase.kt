package com.fitbandtracker.app.domain.usecase

import com.fitbandtracker.app.domain.model.AdaptiveHydrationStatus
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.model.WorkoutSession
import javax.inject.Inject
import kotlin.math.roundToInt

class CalculateAdaptiveHydrationUseCase @Inject constructor() {

    operator fun invoke(
        consumedMl: Int,
        todayWorkouts: List<WorkoutSession>,
        settings: UserSettings
    ): AdaptiveHydrationStatus {
        val workoutBonusMl = todayWorkouts.sumOf { workout ->
            val factor = workout.durationMinutes / 30.0
            (workout.type.waterBonusPer30MinMl * factor).roundToInt()
        }

        val totalTarget = (settings.baseWaterTargetMl + workoutBonusMl).coerceAtLeast(500)
        val remaining = (totalTarget - consumedMl).coerceAtLeast(0)
        val progress = (consumedMl.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)

        return AdaptiveHydrationStatus(
            consumedMl = consumedMl,
            baseTargetMl = settings.baseWaterTargetMl,
            workoutBonusMl = workoutBonusMl,
            totalTargetMl = totalTarget,
            remainingMl = remaining,
            progressFraction = progress,
            isGoalReached = consumedMl >= totalTarget
        )
    }
}
