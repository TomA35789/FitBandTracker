package com.fitbandtracker.app.domain.model

data class WaterLog(
    val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val amountMl: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AdaptiveHydrationStatus(
    val consumedMl: Int,
    val baseTargetMl: Int,
    val workoutBonusMl: Int,
    val totalTargetMl: Int,
    val remainingMl: Int,
    val progressFraction: Float,
    val isGoalReached: Boolean
)
