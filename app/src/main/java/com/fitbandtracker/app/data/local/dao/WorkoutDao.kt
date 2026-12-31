package com.fitbandtracker.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitbandtracker.app.data.local.entity.StrengthSetEntity
import com.fitbandtracker.app.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_sessions ORDER BY startTimeMillis DESC")
    fun observeAll(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE date = :date ORDER BY startTimeMillis DESC")
    fun observeForDate(date: String): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun observeInRange(startDate: String, endDate: String): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE date = :date ORDER BY startTimeMillis DESC")
    suspend fun getForDate(date: String): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    suspend fun getInRange(startDate: String, endDate: String): List<WorkoutSessionEntity>

    @Query("SELECT * FROM workout_sessions WHERE externalId = :externalId LIMIT 1")
    suspend fun getByExternalId(externalId: String): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutSessionEntity): Long

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Query("SELECT * FROM strength_sets WHERE workoutId = :workoutId ORDER BY exerciseName ASC, setNumber ASC")
    fun observeSetsForWorkout(workoutId: Long): Flow<List<StrengthSetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: StrengthSetEntity): Long

    @Query("DELETE FROM strength_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query(
        """
        SELECT * FROM strength_sets
        WHERE LOWER(exerciseName) = LOWER(:exerciseName)
          AND date = (
              SELECT MAX(date) FROM strength_sets
              WHERE LOWER(exerciseName) = LOWER(:exerciseName)
                AND date < :beforeDate
          )
        ORDER BY setNumber ASC
        """
    )
    suspend fun getPreviousSessionSetsForExercise(exerciseName: String, beforeDate: String): List<StrengthSetEntity>

    @Query("SELECT DISTINCT exerciseName FROM strength_sets ORDER BY exerciseName ASC")
    suspend fun getDistinctExerciseNames(): List<String>
}
