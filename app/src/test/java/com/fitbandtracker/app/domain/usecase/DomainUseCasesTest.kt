package com.fitbandtracker.app.domain.usecase

import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainUseCasesTest {

    @Test
    fun adaptiveHydrationAddsWorkoutBonus() {
        val useCase = CalculateAdaptiveHydrationUseCase()
        val settings = UserSettings(baseWaterTargetMl = 2000)
        val workouts = listOf(
            WorkoutSession(
                date = "2026-12-31",
                type = WorkoutType.RUNNING, // 350 ml per 30 min
                title = "Run 60m",
                durationMinutes = 60,
                caloriesBurned = 600
            )
        )

        val status = useCase(consumedMl = 1000, todayWorkouts = workouts, settings = settings)
        assertEquals(700, status.workoutBonusMl)
        assertEquals(2700, status.totalTargetMl)
        assertEquals(1700, status.remainingMl)
    }

    @Test
    fun recoveryScoreReflectsGoodSleepAndLowRhr() {
        val useCase = CalculateRecoveryScoreUseCase()
        val settings = UserSettings(baselineRestingHr = 60, targetSleepMinutes = 480)
        val snapshot = BiometricSnapshot(
            date = "2026-12-31",
            restingHeartRate = 56,
            sleepDurationMinutes = 480,
            deepSleepMinutes = 100,
            remSleepMinutes = 100
        )

        val recovery = useCase(snapshot, settings)
        assertTrue("Expected high recovery score, got ${recovery.score}", recovery.score >= 90)
    }

    @Test
    fun dynamicCalorieBudgetAdjustsWithActiveCalories() {
        val useCase = CalculateDynamicCalorieBudgetUseCase()
        val today = "2026-12-31"
        val settings = UserSettings(bmrCalories = 1800, dailyCalorieGoalOffset = -200)
        val snapshots = listOf(
            BiometricSnapshot(date = today, activeCalories = 500, totalCalories = 2300)
        )
        val foods = listOf(
            FoodEntry(
                date = today,
                mealType = MealType.LUNCH,
                name = "Bowl",
                calories = 800.0,
                proteinGrams = 50.0,
                carbsGrams = 80.0,
                fatGrams = 20.0
            )
        )

        val budget = useCase(settings, today, foods, snapshots, emptyList())
        assertEquals(2100, budget.dynamicDailyBudget)
        assertEquals(1300, budget.remainingToday)
    }
}
