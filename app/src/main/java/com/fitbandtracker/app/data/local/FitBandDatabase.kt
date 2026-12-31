package com.fitbandtracker.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.fitbandtracker.app.data.local.dao.BiometricDao
import com.fitbandtracker.app.data.local.dao.FoodDao
import com.fitbandtracker.app.data.local.dao.UserSettingsDao
import com.fitbandtracker.app.data.local.dao.WaterDao
import com.fitbandtracker.app.data.local.dao.WorkoutDao
import com.fitbandtracker.app.data.local.entity.BiometricSnapshotEntity
import com.fitbandtracker.app.data.local.entity.FavoriteMealEntity
import com.fitbandtracker.app.data.local.entity.FoodEntryEntity
import com.fitbandtracker.app.data.local.entity.StrengthSetEntity
import com.fitbandtracker.app.data.local.entity.UserSettingsEntity
import com.fitbandtracker.app.data.local.entity.WaterLogEntity
import com.fitbandtracker.app.data.local.entity.WorkoutSessionEntity

@Database(
    entities = [
        FoodEntryEntity::class,
        FavoriteMealEntity::class,
        WaterLogEntity::class,
        WorkoutSessionEntity::class,
        StrengthSetEntity::class,
        BiometricSnapshotEntity::class,
        UserSettingsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FitBandDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun waterDao(): WaterDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun biometricDao(): BiometricDao
    abstract fun userSettingsDao(): UserSettingsDao
}
