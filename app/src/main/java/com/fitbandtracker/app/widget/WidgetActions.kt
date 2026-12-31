package com.fitbandtracker.app.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.fitbandtracker.app.domain.repository.BiometricRepository
import com.fitbandtracker.app.domain.repository.HydrationRepository
import com.fitbandtracker.app.domain.repository.NutritionRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.CalculateAdaptiveHydrationUseCase
import com.fitbandtracker.app.domain.usecase.CalculateDynamicCalorieBudgetUseCase
import com.fitbandtracker.app.domain.usecase.DateUtils
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun nutritionRepository(): NutritionRepository
    fun hydrationRepository(): HydrationRepository
    fun workoutRepository(): WorkoutRepository
    fun biometricRepository(): BiometricRepository
    fun settingsRepository(): SettingsRepository
    fun calculateDynamicCalorieBudget(): CalculateDynamicCalorieBudgetUseCase
    fun calculateAdaptiveHydration(): CalculateAdaptiveHydrationUseCase
}

class AddWaterWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        entryPoint.hydrationRepository().addWater(DateUtils.todayIso(), 250)
        FitBandGlanceWidget().updateAll(context)
    }
}
