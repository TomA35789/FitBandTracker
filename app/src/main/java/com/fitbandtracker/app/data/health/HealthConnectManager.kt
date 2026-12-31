package com.fitbandtracker.app.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectSyncPayload(
    val snapshots: List<BiometricSnapshot>,
    val workouts: List<WorkoutSession>
)

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    )

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(requiredPermissions)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readRecentDays(days: Long = 7): Result<HealthConnectSyncPayload> {
        val client = getClientOrNull()
            ?: return Result.failure(IllegalStateException("Health Connect indisponible sur cet appareil."))

        if (!hasAllPermissions()) {
            return Result.failure(SecurityException("Permissions Health Connect requises pour synchroniser la Band 10 Pro."))
        }

        return runCatching {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startDay = today.minusDays(days - 1)
            val nowMillis = System.currentTimeMillis()

            val snapshots = mutableListOf<BiometricSnapshot>()
            val allWorkouts = mutableListOf<WorkoutSession>()

            for (offset in 0 until days) {
                val date = startDay.plusDays(offset)
                val dayStart = date.atStartOfDay(zone).toInstant()
                val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
                val sleepStart = date.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
                val sleepEnd = date.atTime(15, 0).atZone(zone).toInstant()

                val stepsRecords = client.readRecords(
                    ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                ).records
                val stepsTotal = stepsRecords.sumOf { it.count }.toInt()

                val activeCalRecords = client.readRecords(
                    ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                ).records
                val activeCal = activeCalRecords.sumOf { it.energy.inKilocalories }.roundToInt()

                val totalCalRecords = client.readRecords(
                    ReadRecordsRequest(TotalCaloriesBurnedRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                ).records
                val totalCal = totalCalRecords.sumOf { it.energy.inKilocalories }.roundToInt()

                val hrRecords = client.readRecords(
                    ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                ).records
                val hrSamples = hrRecords.flatMap { it.samples }.map { it.beatsPerMinute.toInt() }
                val avgHr = if (hrSamples.isNotEmpty()) hrSamples.average().roundToInt() else null
                val maxHr = hrSamples.maxOrNull()

                val rhrRecords = client.readRecords(
                    ReadRecordsRequest(RestingHeartRateRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                ).records
                val restingHr = rhrRecords.map { it.beatsPerMinute.toInt() }
                    .takeIf { it.isNotEmpty() }
                    ?.average()
                    ?.roundToInt()

                val sleepRecords = client.readRecords(
                    ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(sleepStart, sleepEnd))
                ).records
                var sleepTotalMin = 0
                var deepMin = 0
                var remMin = 0
                sleepRecords.forEach { session ->
                    sleepTotalMin += Duration.between(session.startTime, session.endTime).toMinutes().toInt().coerceAtLeast(0)
                    session.stages.forEach { stage ->
                        val dur = Duration.between(stage.startTime, stage.endTime).toMinutes().toInt().coerceAtLeast(0)
                        when (stage.stage) {
                            SleepSessionRecord.STAGE_TYPE_DEEP -> deepMin += dur
                            SleepSessionRecord.STAGE_TYPE_REM -> remMin += dur
                        }
                    }
                }

                val exerciseRecords = client.readRecords(
                    ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                ).records

                exerciseRecords.forEach { ex ->
                    val durationMin = Duration.between(ex.startTime, ex.endTime).toMinutes().toInt().coerceAtLeast(1)
                    val exActiveKcal = client.readRecords(
                        ReadRecordsRequest(
                            ActiveCaloriesBurnedRecord::class,
                            TimeRangeFilter.between(ex.startTime, ex.endTime)
                        )
                    ).records.sumOf { it.energy.inKilocalories }.roundToInt()

                    val exHrSamples = client.readRecords(
                        ReadRecordsRequest(
                            HeartRateRecord::class,
                            TimeRangeFilter.between(ex.startTime, ex.endTime)
                        )
                    ).records.flatMap { it.samples }.map { it.beatsPerMinute.toInt() }

                    val workoutType = mapExerciseType(ex.exerciseType)
                    val estimatedKcal = if (exActiveKcal > 0) exActiveKcal else durationMin * 7

                    allWorkouts.add(
                        WorkoutSession(
                            date = date.toString(),
                            type = workoutType,
                            title = ex.title?.takeIf { it.isNotBlank() } ?: "${workoutType.displayName} (Band 10 Pro)",
                            durationMinutes = durationMin,
                            caloriesBurned = estimatedKcal,
                            avgHeartRate = exHrSamples.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
                            maxHeartRate = exHrSamples.maxOrNull(),
                            notes = ex.notes.orEmpty(),
                            source = "HEALTH_CONNECT",
                            externalId = ex.metadata.id,
                            startTimeMillis = ex.startTime.toEpochMilli(),
                            endTimeMillis = ex.endTime.toEpochMilli()
                        )
                    )
                }

                snapshots.add(
                    BiometricSnapshot(
                        date = date.toString(),
                        steps = stepsTotal,
                        activeCalories = activeCal,
                        totalCalories = totalCal,
                        avgHeartRate = avgHr,
                        restingHeartRate = restingHr,
                        maxHeartRate = maxHr,
                        sleepDurationMinutes = sleepTotalMin,
                        deepSleepMinutes = deepMin,
                        remSleepMinutes = remMin,
                        lastSyncedMillis = nowMillis
                    )
                )
            }

            HealthConnectSyncPayload(snapshots = snapshots, workouts = allWorkouts)
        }
    }

    private fun mapExerciseType(hcType: Int): WorkoutType {
        return when (hcType) {
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> WorkoutType.RUNNING

            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
            ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> WorkoutType.STRENGTH

            ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> WorkoutType.CYCLING

            ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> WorkoutType.HIIT

            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> WorkoutType.SWIMMING

            ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> WorkoutType.WALKING

            else -> WorkoutType.OTHER
        }
    }
}
