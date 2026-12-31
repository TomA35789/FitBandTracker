package com.fitbandtracker.app.di

import android.content.Context
import androidx.room.Room
import com.fitbandtracker.app.data.local.FitBandDatabase
import com.fitbandtracker.app.data.local.dao.BiometricDao
import com.fitbandtracker.app.data.local.dao.FoodDao
import com.fitbandtracker.app.data.local.dao.UserSettingsDao
import com.fitbandtracker.app.data.local.dao.WaterDao
import com.fitbandtracker.app.data.local.dao.WorkoutDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FitBandDatabase =
        Room.databaseBuilder(
            context,
            FitBandDatabase::class.java,
            "fitband_tracker.db"
        ).fallbackToDestructiveMigration().build()

    @Provides
    fun provideFoodDao(db: FitBandDatabase): FoodDao = db.foodDao()

    @Provides
    fun provideWaterDao(db: FitBandDatabase): WaterDao = db.waterDao()

    @Provides
    fun provideWorkoutDao(db: FitBandDatabase): WorkoutDao = db.workoutDao()

    @Provides
    fun provideBiometricDao(db: FitBandDatabase): BiometricDao = db.biometricDao()

    @Provides
    fun provideUserSettingsDao(db: FitBandDatabase): UserSettingsDao = db.userSettingsDao()
}
