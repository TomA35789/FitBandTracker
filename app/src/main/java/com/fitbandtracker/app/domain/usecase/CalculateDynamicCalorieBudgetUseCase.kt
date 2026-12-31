package com.fitbandtracker.app.domain.usecase

import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.DynamicCalorieBudget
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.model.WorkoutSession
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

class CalculateDynamicCalorieBudgetUseCase @Inject constructor() {

    operator fun invoke(
        settings: UserSettings,
        todayDate: String,
        weekFoodEntries: List<FoodEntry>,
        weekSnapshots: List<BiometricSnapshot>,
        weekWorkouts: List<WorkoutSession>
    ): DynamicCalorieBudget {
        val snapshotsByDate = weekSnapshots.associateBy { it.date }
        val workoutsByDate = weekWorkouts.groupBy { it.date }
        val foodByDate = weekFoodEntries.groupBy { it.date }

        val last7Dates = DateUtils.dateSequence(days = 7, endDateIso = todayDate)

        var weeklyTargetTotal = 0
        var weeklyConsumedTotal = 0
        var todayActiveBurn = 0
        var todayTotalBurn = settings.bmrCalories
        var todayDynamicBudget = (settings.bmrCalories + settings.dailyCalorieGoalOffset).coerceAtLeast(1200)
        var todayConsumed = 0

        last7Dates.forEach { date ->
            val snapshot = snapshotsByDate[date]
            val workoutsKcal = workoutsByDate[date].orEmpty().sumOf { it.caloriesBurned }
            val activeFromBand = snapshot?.activeCalories ?: 0
            val resolvedActive = max(activeFromBand, workoutsKcal)

            val totalBurn = when {
                snapshot != null && snapshot.totalCalories > settings.bmrCalories -> snapshot.totalCalories
                else -> settings.bmrCalories + resolvedActive
            }

            val dailyBudget = (totalBurn + settings.dailyCalorieGoalOffset).coerceAtLeast(1200)
            val consumed = foodByDate[date].orEmpty().sumOf { it.calories }.roundToInt()

            weeklyTargetTotal += dailyBudget
            weeklyConsumedTotal += consumed

            if (date == todayDate) {
                todayActiveBurn = resolvedActive
                todayTotalBurn = totalBurn
                todayDynamicBudget = dailyBudget
                todayConsumed = consumed
            }
        }

        val weeklyBalance = weeklyTargetTotal - weeklyConsumedTotal
        val smoothedDailyAllowance = (weeklyTargetTotal / 7.0).roundToInt()

        return DynamicCalorieBudget(
            baseBmrAndDailyTarget = settings.bmrCalories,
            activeCaloriesFromBand = todayActiveBurn,
            totalBurnedEstimate = todayTotalBurn,
            dynamicDailyBudget = todayDynamicBudget,
            consumedToday = todayConsumed,
            remainingToday = todayDynamicBudget - todayConsumed,
            weeklyTargetTotal = weeklyTargetTotal,
            weeklyConsumedTotal = weeklyConsumedTotal,
            weeklySmoothedDailyAllowance = smoothedDailyAllowance,
            weeklyBalance = weeklyBalance
        )
    }
}
