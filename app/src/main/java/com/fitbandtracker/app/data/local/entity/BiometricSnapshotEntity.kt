package com.fitbandtracker.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "biometric_snapshots")
data class BiometricSnapshotEntity(
    @PrimaryKey val date: String,
    val steps: Int = 0,
    val activeCalories: Int = 0,
    val totalCalories: Int = 0,
    val avgHeartRate: Int? = null,
    val minHeartRate: Int? = null,
    val restingHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    val latestHeartRateBpm: Int? = null,
    val latestHeartRateTimeMillis: Long? = null,
    val heartRateSamplesCount24h: Int = 0,
    val heartRateSparklineCsv: String = "",
    val sleepDurationMinutes: Int = 0,
    val deepSleepMinutes: Int = 0,
    val remSleepMinutes: Int = 0,
    val lastSyncedMillis: Long = 0L
)
