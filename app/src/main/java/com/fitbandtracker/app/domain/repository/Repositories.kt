package com.fitbandtracker.app.domain.repository

import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.FavoriteMeal
import com.fitbandtracker.app.domain.model.FoodEntry
import com.fitbandtracker.app.domain.model.FoodProductSearchResult
import com.fitbandtracker.app.domain.model.MealType
import com.fitbandtracker.app.domain.model.StrengthSet
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.model.WaterLog
import com.fitbandtracker.app.domain.model.WorkoutSession
import kotlinx.coroutines.flow.Flow

interface NutritionRepository {
    fun observeFoodEntriesForDate(date: String): Flow<List<FoodEntry>>
    fun observeFoodEntriesInRange(startDate: String, endDate: String): Flow<List<FoodEntry>>
    suspend fun getFoodEntriesForDate(date: String): List<FoodEntry>
    suspend fun getFoodEntriesInRange(startDate: String, endDate: String): List<FoodEntry>
    suspend fun addFoodEntry(entry: FoodEntry): Long
    suspend fun deleteFoodEntry(id: Long)
    suspend fun cloneMealFromYesterday(yesterdayDate: String, todayDate: String, mealType: MealType): Int

    fun observeFavoriteMeals(): Flow<List<FavoriteMeal>>
    suspend fun saveFavoriteMeal(favorite: FavoriteMeal): Long
    suspend fun deleteFavoriteMeal(id: Long)

    suspend fun searchProducts(query: String): Result<List<FoodProductSearchResult>>
    suspend fun lookupBarcode(barcode: String): Result<FoodProductSearchResult?>
}

interface HydrationRepository {
    fun observeWaterLogsForDate(date: String): Flow<List<WaterLog>>
    fun observeTotalWaterForDate(date: String): Flow<Int>
    fun observeWaterLogsInRange(startDate: String, endDate: String): Flow<List<WaterLog>>
    suspend fun getTotalWaterForDate(date: String): Int
    suspend fun getWaterLogsInRange(startDate: String, endDate: String): List<WaterLog>
    suspend fun addWater(date: String, amountMl: Int): Long
    suspend fun deleteWaterLog(id: Long)
}

interface WorkoutRepository {
    fun observeAllWorkouts(): Flow<List<WorkoutSession>>
    fun observeWorkoutsForDate(date: String): Flow<List<WorkoutSession>>
    fun observeWorkoutsInRange(startDate: String, endDate: String): Flow<List<WorkoutSession>>
    suspend fun getWorkoutsForDate(date: String): List<WorkoutSession>
    suspend fun getWorkoutsInRange(startDate: String, endDate: String): List<WorkoutSession>
    suspend fun insertWorkout(session: WorkoutSession): Long
    suspend fun upsertHealthConnectWorkout(session: WorkoutSession): Boolean // returns true if newly inserted
    suspend fun deleteWorkout(id: Long)

    fun observeSetsForWorkout(workoutId: Long): Flow<List<StrengthSet>>
    suspend fun addStrengthSet(set: StrengthSet): Long
    suspend fun deleteStrengthSet(id: Long)
    suspend fun getPreviousSessionSetsForExercise(exerciseName: String, beforeDate: String): List<StrengthSet>
    suspend fun getDistinctExerciseNames(): List<String>
}

interface BiometricRepository {
    fun observeSnapshotForDate(date: String): Flow<BiometricSnapshot?>
    fun observeSnapshotsInRange(startDate: String, endDate: String): Flow<List<BiometricSnapshot>>
    suspend fun getSnapshotForDate(date: String): BiometricSnapshot?
    suspend fun getSnapshotsInRange(startDate: String, endDate: String): List<BiometricSnapshot>
    suspend fun saveSnapshot(snapshot: BiometricSnapshot)
}

interface SettingsRepository {
    fun observeSettings(): Flow<UserSettings>
    suspend fun getSettings(): UserSettings
    suspend fun saveSettings(settings: UserSettings)
}
