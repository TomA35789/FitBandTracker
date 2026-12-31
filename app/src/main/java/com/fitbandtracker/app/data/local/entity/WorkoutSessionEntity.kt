package com.fitbandtracker.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["date"]), Index(value = ["externalId"])]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val type: String,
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
    val source: String = "MANUAL",
    val externalId: String? = null,
    val startTimeMillis: Long = System.currentTimeMillis(),
    val endTimeMillis: Long = System.currentTimeMillis()
)
