package com.fitbandtracker.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitbandtracker.app.data.local.entity.BiometricSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BiometricDao {
    @Query("SELECT * FROM biometric_snapshots WHERE date = :date LIMIT 1")
    fun observeForDate(date: String): Flow<BiometricSnapshotEntity?>

    @Query("SELECT * FROM biometric_snapshots WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun observeInRange(startDate: String, endDate: String): Flow<List<BiometricSnapshotEntity>>

    @Query("SELECT * FROM biometric_snapshots WHERE date = :date LIMIT 1")
    suspend fun getForDate(date: String): BiometricSnapshotEntity?

    @Query("SELECT * FROM biometric_snapshots WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    suspend fun getInRange(startDate: String, endDate: String): List<BiometricSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: BiometricSnapshotEntity)
}
