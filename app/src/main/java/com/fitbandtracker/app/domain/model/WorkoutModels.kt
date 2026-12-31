package com.fitbandtracker.app.domain.model

enum class WorkoutType(val displayName: String, val waterBonusPer30MinMl: Int) {
    RUNNING("Course", 350),
    STRENGTH("Musculation", 250),
    CYCLING("Vélo", 300),
    HIIT("HIIT", 400),
    SWIMMING("Natation", 250),
    WALKING("Marche", 150),
    OTHER("Autre", 200)
}

data class WorkoutSession(
    val id: Long = 0L,
    val date: String, // YYYY-MM-DD
    val type: WorkoutType,
    val title: String,
    val durationMinutes: Int,
    val caloriesBurned: Int,
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val zone1Minutes: Int = 0,
    val zone2Minutes: Int = 0,
    val zone3Minutes: Int = 0,
    val zone4Minutes: Int = 0,
    val zone5Minutes: Int = 0,
    val notes: String = "",
    val source: String = "MANUAL", // MANUAL or HEALTH_CONNECT
    val externalId: String? = null,
    val startTimeMillis: Long = System.currentTimeMillis(),
    val endTimeMillis: Long = System.currentTimeMillis()
)

data class StrengthSet(
    val id: Long = 0L,
    val workoutId: Long,
    val date: String,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ExercisePreviousPerformance(
    val exerciseName: String,
    val previousDate: String,
    val sets: List<StrengthSet>
)
