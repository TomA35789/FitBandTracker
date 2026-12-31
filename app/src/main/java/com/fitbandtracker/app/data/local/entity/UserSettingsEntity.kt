package com.fitbandtracker.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val bmrCalories: Int = 1750,
    val dailyCalorieGoalOffset: Int = -250,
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
    val darkThemeMode: String = "SYSTEM"
)
