package com.fitbandtracker.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.fitbandtracker.app.MainActivity
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.domain.usecase.FormatUtils
import dagger.hilt.android.EntryPointAccessors

class FitBandGlanceWidget : GlanceAppWidget() {

    private data class WidgetUiData(
        val remainingCalories: Int,
        val dailyBudget: Int,
        val waterConsumedMl: Int,
        val waterTargetMl: Int
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
            GlanceTheme {
                WidgetContent(context = context, data = data)
            }
        }
    }

    private suspend fun loadWidgetData(context: Context): WidgetUiData {
        return runCatching {
            val ep = EntryPointAccessors.fromApplication(
                context.applicationContext,
                WidgetEntryPoint::class.java
            )
            val today = DateUtils.todayIso()
            val start7 = DateUtils.daysAgoIso(6, today)
            val settings = ep.settingsRepository().getSettings()
            val weekFood = ep.nutritionRepository().getFoodEntriesInRange(start7, today)
            val weekSnapshots = ep.biometricRepository().getSnapshotsInRange(start7, today)
            val weekWorkouts = ep.workoutRepository().getWorkoutsInRange(start7, today)
            val todayWorkouts = weekWorkouts.filter { it.date == today }
            val consumedWater = ep.hydrationRepository().getTotalWaterForDate(today)

            val budget = ep.calculateDynamicCalorieBudget()(
                settings = settings,
                todayDate = today,
                weekFoodEntries = weekFood,
                weekSnapshots = weekSnapshots,
                weekWorkouts = weekWorkouts
            )
            val hydration = ep.calculateAdaptiveHydration()(
                consumedMl = consumedWater,
                todayWorkouts = todayWorkouts,
                settings = settings
            )

            WidgetUiData(
                remainingCalories = budget.remainingToday,
                dailyBudget = budget.dynamicDailyBudget,
                waterConsumedMl = hydration.consumedMl,
                waterTargetMl = hydration.totalTargetMl
            )
        }.getOrElse {
            WidgetUiData(
                remainingCalories = 1800,
                dailyBudget = 2000,
                waterConsumedMl = 0,
                waterTargetMl = 2200
            )
        }
    }

    @Composable
    private fun WidgetContent(context: Context, data: WidgetUiData) {
        val bgColor = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF0F172A))
        val textPrimary = ColorProvider(day = Color(0xFF0F172A), night = Color(0xFFF8FAFC))
        val textSecondary = ColorProvider(day = Color(0xFF475569), night = Color(0xFF94A3B8))
        val emerald = ColorProvider(day = Color(0xFF059669), night = Color(0xFF34D399))
        val sky = ColorProvider(day = Color(0xFF0284C7), night = Color(0xFF38BDF8))

        val scannerIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_SCANNER, true)
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgColor)
                .cornerRadius(16.dp)
                .padding(12.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "FitBandTracker",
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = "${FormatUtils.formatInt(data.remainingCalories)} kcal",
                        style = TextStyle(
                            color = emerald,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "restantes sur ${FormatUtils.formatInt(data.dailyBudget)}",
                        style = TextStyle(color = textSecondary, fontSize = 11.sp)
                    )
                }

                Column(horizontalAlignment = Alignment.Horizontal.End) {
                    Text(
                        text = "Hydratation",
                        style = TextStyle(color = textSecondary, fontSize = 11.sp)
                    )
                    Text(
                        text = "${FormatUtils.formatInt(data.waterConsumedMl)} ml",
                        style = TextStyle(
                            color = sky,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "sur ${FormatUtils.formatInt(data.waterTargetMl)} ml",
                        style = TextStyle(color = textPrimary, fontSize = 11.sp)
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Button(
                    text = "+250 ml",
                    onClick = actionRunCallback<AddWaterWidgetAction>(),
                    modifier = GlanceModifier.defaultWeight(),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = sky,
                        contentColor = ColorProvider(day = Color.White, night = Color(0xFF0F172A))
                    )
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Button(
                    text = "Scanner",
                    onClick = actionStartActivity(scannerIntent),
                    modifier = GlanceModifier.defaultWeight(),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = emerald,
                        contentColor = ColorProvider(day = Color.White, night = Color(0xFF0F172A))
                    )
                )
            }
        }
    }
}

class FitBandGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FitBandGlanceWidget()
}
