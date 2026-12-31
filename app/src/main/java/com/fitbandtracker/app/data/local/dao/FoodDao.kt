package com.fitbandtracker.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitbandtracker.app.data.local.entity.FavoriteMealEntity
import com.fitbandtracker.app.data.local.entity.FoodEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entries WHERE date = :date ORDER BY timestampMillis DESC")
    fun observeForDate(date: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, timestampMillis ASC")
    fun observeInRange(startDate: String, endDate: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE date = :date ORDER BY timestampMillis ASC")
    suspend fun getForDate(date: String): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries WHERE date = :date AND mealType = :mealType ORDER BY timestampMillis ASC")
    suspend fun getForDateAndMeal(date: String, mealType: String): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, timestampMillis ASC")
    suspend fun getInRange(startDate: String, endDate: String): List<FoodEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FoodEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<FoodEntryEntity>)

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("SELECT * FROM favorite_meals ORDER BY name ASC")
    fun observeFavorites(): Flow<List<FavoriteMealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteMealEntity): Long

    @Query("DELETE FROM favorite_meals WHERE id = :id")
    suspend fun deleteFavorite(id: Long)
}
