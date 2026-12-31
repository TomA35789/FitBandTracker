package com.fitbandtracker.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "food_entries",
    indices = [Index(value = ["date"])]
)
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val date: String,
    val mealType: String,
    val name: String,
    val brand: String = "",
    val barcode: String? = null,
    val servingGrams: Double = 100.0,
    val calories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val timestampMillis: Long = System.currentTimeMillis()
)
