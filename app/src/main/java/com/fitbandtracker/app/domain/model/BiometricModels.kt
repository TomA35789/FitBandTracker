package com.fitbandtracker.app.domain.model

data class BiometricSnapshot(
    val date: String, // YYYY-MM-DD
    val steps: Int = 0,
    val activeCalories: Int = 0,
    val totalCalories: Int = 0,
    val avgHeartRate: Int? = null,
    val restingHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val sleepDurationMinutes: Int = 0,
    val deepSleepMinutes: Int = 0,
    val remSleepMinutes: Int = 0,
    val lastSyncedMillis: Long = 0L
)

data class RecoveryScore(
    val score: Int, // 0..100
    val statusLabel: String,
    val recommendation: String,
    val restingHrDelta: Int?,
    val sleepHours: Double
)

data class DynamicCalorieBudget(
    val baseBmrAndDailyTarget: Int,
    val activeCaloriesFromBand: Int,
    val totalBurnedEstimate: Int,
    val dynamicDailyBudget: Int,
    val consumedToday: Int,
    val remainingToday: Int,
    val weeklyTargetTotal: Int,
    val weeklyConsumedTotal: Int,
    val weeklySmoothedDailyAllowance: Int,
    val weeklyBalance: Int
)

data class DailyTrendPoint(
    val date: String,
    val label: String,
    val caloriesConsumed: Int,
    val caloriesBurned: Int,
    val steps: Int,
    val waterMl: Int,
    val restingHeartRate: Int?
)

data class BleHeartRateState(
    val isScanning: Boolean = false,
    val isConnected: Boolean = false,
    val deviceName: String? = null,
    val deviceAddress: String? = null,
    val currentBpm: Int? = null,
    val statusMessage: String = "Déconnecté"
)
