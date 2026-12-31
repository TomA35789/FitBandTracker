package com.fitbandtracker.app.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.fitbandtracker.app.domain.repository.BiometricRepository
import com.fitbandtracker.app.domain.repository.HydrationRepository
import com.fitbandtracker.app.domain.repository.NutritionRepository
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import com.fitbandtracker.app.domain.usecase.DateUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class MonthlyReportExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nutritionRepository: NutritionRepository,
    private val hydrationRepository: HydrationRepository,
    private val workoutRepository: WorkoutRepository,
    private val biometricRepository: BiometricRepository
) {
    private data class DailyExportRow(
        val date: String,
        val caloriesIn: Int,
        val proteinG: Int,
        val carbsG: Int,
        val fatG: Int,
        val waterMl: Int,
        val steps: Int,
        val activeKcal: Int,
        val restingHr: Int?,
        val sleepMin: Int,
        val workoutsCount: Int
    )

    private suspend fun collectLast30Days(): List<DailyExportRow> {
        val dates = DateUtils.dateSequence(days = 30)
        val start = dates.first()
        val end = dates.last()

        val foods = nutritionRepository.getFoodEntriesInRange(start, end).groupBy { it.date }
        val waters = hydrationRepository.getWaterLogsInRange(start, end).groupBy { it.date }
        val workouts = workoutRepository.getWorkoutsInRange(start, end).groupBy { it.date }
        val biometrics = biometricRepository.getSnapshotsInRange(start, end).associateBy { it.date }

        return dates.map { date ->
            val dayFood = foods[date].orEmpty()
            val dayWater = waters[date].orEmpty().sumOf { it.amountMl }
            val dayWorkouts = workouts[date].orEmpty()
            val bio = biometrics[date]

            DailyExportRow(
                date = date,
                caloriesIn = dayFood.sumOf { it.calories }.roundToInt(),
                proteinG = dayFood.sumOf { it.proteinGrams }.roundToInt(),
                carbsG = dayFood.sumOf { it.carbsGrams }.roundToInt(),
                fatG = dayFood.sumOf { it.fatGrams }.roundToInt(),
                waterMl = dayWater,
                steps = bio?.steps ?: 0,
                activeKcal = maxOf(bio?.activeCalories ?: 0, dayWorkouts.sumOf { it.caloriesBurned }),
                restingHr = bio?.restingHeartRate,
                sleepMin = bio?.sleepDurationMinutes ?: 0,
                workoutsCount = dayWorkouts.size
            )
        }
    }

    suspend fun exportMonthlyCsv(): Result<Uri> = runCatching {
        val rows = collectLast30Days()
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "FitBandTracker_Rapport_30j_${DateUtils.todayIso()}.csv")

        val sb = StringBuilder()
        sb.appendLine("Date,Calories_In_kcal,Proteines_g,Glucides_g,Lipides_g,Eau_ml,Pas,Calories_Actives_kcal,FC_Repos_bpm,Sommeil_min,Seances")
        rows.forEach { r ->
            sb.appendLine(
                "${r.date},${r.caloriesIn},${r.proteinG},${r.carbsG},${r.fatG},${r.waterMl},${r.steps},${r.activeKcal},${r.restingHr ?: ""},${r.sleepMin},${r.workoutsCount}"
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun exportMonthlyPdf(): Result<Uri> = runCatching {
        val rows = collectLast30Days()
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "FitBandTracker_Rapport_30j_${DateUtils.todayIso()}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595 // A4 portrait @ 72dpi
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 9f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var y = 42f
        canvas.drawText("FitBandTracker — Bilan Mensuel (30 jours)", 32f, y, titlePaint)
        y += 18f
        canvas.drawText("Généré le ${DateUtils.todayIso()} • Band 10 Pro + Nutrition & Hydratation", 32f, y, subtitlePaint)
        y += 22f

        val avgKcal = rows.map { it.caloriesIn }.average().roundToInt()
        val avgWater = rows.map { it.waterMl }.average().roundToInt()
        val avgSteps = rows.map { it.steps }.average().roundToInt()
        val totalWorkouts = rows.sumOf { it.workoutsCount }
        canvas.drawText(
            "Moyennes : $avgKcal kcal/j  |  $avgWater ml/j  |  $avgSteps pas/j  |  Séances : $totalWorkouts",
            32f,
            y,
            headerPaint
        )
        y += 16f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 16f

        canvas.drawText("Date", 32f, y, headerPaint)
        canvas.drawText("Kcal In", 105f, y, headerPaint)
        canvas.drawText("P/G/L (g)", 160f, y, headerPaint)
        canvas.drawText("Eau (ml)", 245f, y, headerPaint)
        canvas.drawText("Pas", 308f, y, headerPaint)
        canvas.drawText("Actif", 365f, y, headerPaint)
        canvas.drawText("FCR", 418f, y, headerPaint)
        canvas.drawText("Sommeil", 460f, y, headerPaint)
        canvas.drawText("Sport", 522f, y, headerPaint)
        y += 8f
        canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
        y += 14f

        rows.forEach { row ->
            if (y > pageHeight - 36f) return@forEach
            val sleepLabel = if (row.sleepMin > 0) "${row.sleepMin / 60}h${(row.sleepMin % 60).toString().padStart(2, '0')}" else "-"
            canvas.drawText(row.date, 32f, y, bodyPaint)
            canvas.drawText("${row.caloriesIn}", 105f, y, bodyPaint)
            canvas.drawText("${row.proteinG}/${row.carbsG}/${row.fatG}", 160f, y, bodyPaint)
            canvas.drawText("${row.waterMl}", 245f, y, bodyPaint)
            canvas.drawText("${row.steps}", 308f, y, bodyPaint)
            canvas.drawText("${row.activeKcal}", 365f, y, bodyPaint)
            canvas.drawText(row.restingHr?.toString() ?: "-", 418f, y, bodyPaint)
            canvas.drawText(sleepLabel, 460f, y, bodyPaint)
            canvas.drawText("${row.workoutsCount}", 522f, y, bodyPaint)
            y += 22f
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out ->
            pdf.writeTo(out)
        }
        pdf.close()

        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
