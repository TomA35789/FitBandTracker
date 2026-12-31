package com.fitbandtracker.app.domain.model

data class UserSettings(
    val id: Int = 1,
    val bmrCalories: Int = 1750,
    val dailyCalorieGoalOffset: Int = -250, // e.g., -250 deficit, 0 maintenance, +250 surplus
    val proteinTargetGrams: Int = 140,
    val carbsTargetGrams: Int = 220,
    val fatTargetGrams: Int = 70,
    val baseWaterTargetMl: Int = 2200,
    val baselineRestingHr: Int = 58,
    val targetSleepMinutes: Int = 480,
    val waterRemindersEnabled: Boolean = true,
    val reminderIntervalMinutes: Int = 90,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 7,
    val darkThemeMode: String = "SYSTEM" // SYSTEM, LIGHT, DARK
)
