package com.fitbandtracker.app.domain.usecase

import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.RecoveryScore
import com.fitbandtracker.app.domain.model.UserSettings
import javax.inject.Inject
import kotlin.math.roundToInt

class CalculateRecoveryScoreUseCase @Inject constructor() {

    operator fun invoke(
        snapshot: BiometricSnapshot?,
        settings: UserSettings
    ): RecoveryScore {
        if (snapshot == null || (snapshot.restingHeartRate == null && snapshot.sleepDurationMinutes == 0)) {
            return RecoveryScore(
                score = 0,
                statusLabel = "En attente de synchro",
                recommendation = "Synchronisez votre Band 10 Pro via Health Connect pour calculer votre score matinal.",
                restingHrDelta = null,
                sleepHours = 0.0
            )
        }

        val targetSleep = settings.targetSleepMinutes.coerceAtLeast(300)
        val sleepRatio = (snapshot.sleepDurationMinutes.toDouble() / targetSleep.toDouble()).coerceIn(0.0, 1.15)
        // Sleep duration contributes up to 50 points
        val sleepDurationScore = (sleepRatio.coerceAtMost(1.0) * 50.0)

        // Deep + REM quality contributes up to 15 points (ideal ~40% of total sleep)
        val restorativeRatio = if (snapshot.sleepDurationMinutes > 0) {
            (snapshot.deepSleepMinutes + snapshot.remSleepMinutes).toDouble() / snapshot.sleepDurationMinutes.toDouble()
        } else 0.0
        val sleepQualityScore = if (snapshot.deepSleepMinutes + snapshot.remSleepMinutes > 0) {
            ((restorativeRatio / 0.40).coerceIn(0.0, 1.0) * 15.0)
        } else {
            // If watch doesn't expose detailed stages, give neutral proportional score
            (sleepRatio.coerceAtMost(1.0) * 10.0)
        }

        // Resting Heart Rate contributes up to 35 points
        val rhrDelta = snapshot.restingHeartRate?.let { it - settings.baselineRestingHr }
        val rhrScore = when {
            rhrDelta == null -> 25.0
            rhrDelta <= 0 -> 35.0
            rhrDelta <= 3 -> 30.0
            rhrDelta <= 6 -> 22.0
            rhrDelta <= 10 -> 14.0
            else -> 6.0
        }

        val totalScore = (sleepDurationScore + sleepQualityScore + rhrScore)
            .roundToInt()
            .coerceIn(1, 100)

        val (label, recommendation) = when {
            totalScore >= 80 -> "Excellente récupération" to "Feu vert pour une séance intense (HIIT ou surcharge progressive)."
            totalScore >= 60 -> "Bonne forme" to "Séance modérée à soutenue recommandée. Restez bien hydraté."
            totalScore >= 40 -> "Récupération modérée" to "Privilégiez du cardio léger (Zone 2), mobilité ou volume réduit."
            else -> "Fatigue détectée" to "Repos actif conseillé aujourd'hui : marche douce, hydratation et sommeil."
        }

        return RecoveryScore(
            score = totalScore,
            statusLabel = label,
            recommendation = recommendation,
            restingHrDelta = rhrDelta,
            sleepHours = snapshot.sleepDurationMinutes / 60.0
        )
    }
}
