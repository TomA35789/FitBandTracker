package com.fitbandtracker.app.domain.usecase

import com.fitbandtracker.app.data.remote.dto.OffNutrimentsDto
import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
                type = WorkoutType.RUNNING,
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

    @Test
    fun flexibleDoubleSerializerHandlesStringsEmptyAndNumbers() {
        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        val payload = """{"energy-kcal_100g":"","proteins_100g":"21,5","carbohydrates_100g":12.3,"fat_100g":null}"""
        val parsed = json.decodeFromString<OffNutrimentsDto>(payload)
        assertNull(parsed.energyKcal100g)
        assertEquals(21.5, parsed.proteins100g!!, 0.001)
        assertEquals(12.3, parsed.carbohydrates100g!!, 0.001)
        assertNull(parsed.fat100g)
    }

    @Test
    fun relativeTimeFormatsCorrectlyInFrench() {
        val now = 1_700_000_000_000L
        assertEquals("À l'instant", FormatUtils.formatRelativeTime(now - 20_000L, now))
        assertEquals("Il y a 5 min", FormatUtils.formatRelativeTime(now - 5 * 60_000L, now))
        assertEquals("Il y a 2h15", FormatUtils.formatRelativeTime(now - 135 * 60_000L, now))
    }
}
