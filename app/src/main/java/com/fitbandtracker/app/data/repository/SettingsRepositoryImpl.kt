package com.fitbandtracker.app.data.repository

import com.fitbandtracker.app.data.local.dao.UserSettingsDao
import com.fitbandtracker.app.data.local.entity.UserSettingsEntity
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dao: UserSettingsDao
) : SettingsRepository {

    override fun observeSettings(): Flow<UserSettings> =
        dao.observeSettings().map { it?.toDomain() ?: UserSettings() }

    override suspend fun getSettings(): UserSettings =
        dao.getSettings()?.toDomain() ?: UserSettings()

    override suspend fun saveSettings(settings: UserSettings) {
        dao.upsert(settings.toEntity())
    }

    private fun UserSettingsEntity.toDomain() = UserSettings(
        id = id,
        bmrCalories = bmrCalories,
        dailyCalorieGoalOffset = dailyCalorieGoalOffset,
        proteinTargetGrams = proteinTargetGrams,
        carbsTargetGrams = carbsTargetGrams,
        fatTargetGrams = fatTargetGrams,
        baseWaterTargetMl = baseWaterTargetMl,
        baselineRestingHr = baselineRestingHr,
        targetSleepMinutes = targetSleepMinutes,
        waterRemindersEnabled = waterRemindersEnabled,
        reminderIntervalMinutes = reminderIntervalMinutes,
        quietHoursStartHour = quietHoursStartHour,
        quietHoursEndHour = quietHoursEndHour,
        darkThemeMode = darkThemeMode
    )

    private fun UserSettings.toEntity() = UserSettingsEntity(
        id = id,
        bmrCalories = bmrCalories,
        dailyCalorieGoalOffset = dailyCalorieGoalOffset,
        proteinTargetGrams = proteinTargetGrams,
        carbsTargetGrams = carbsTargetGrams,
        fatTargetGrams = fatTargetGrams,
        baseWaterTargetMl = baseWaterTargetMl,
        baselineRestingHr = baselineRestingHr,
        targetSleepMinutes = targetSleepMinutes,
        waterRemindersEnabled = waterRemindersEnabled,
        reminderIntervalMinutes = reminderIntervalMinutes,
        quietHoursStartHour = quietHoursStartHour,
        quietHoursEndHour = quietHoursEndHour,
        darkThemeMode = darkThemeMode
    )
}
