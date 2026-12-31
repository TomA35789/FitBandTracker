package com.fitbandtracker.app.data.health

import android.content.Context
import android.content.Intent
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
    val workouts: List<WorkoutSession>,
    val latestHeartRateBpm: Int? = null
)

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val MI_FITNESS_PACKAGES = listOf("com.mi.health", "com.xiaomi.wearable")
    }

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

    fun isMiFitnessInstalled(): Boolean =
        MI_FITNESS_PACKAGES.any { pkg ->
            context.packageManager.getLaunchIntentForPackage(pkg) != null
        }

    fun createMiFitnessLaunchIntent(): Intent? {
        for (pkg in MI_FITNESS_PACKAGES) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return intent
            }
        }
        return null
    }

    fun createHealthConnectSettingsIntent(): Intent {
        return Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (checkAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun getGrantedPermissions(): Set<String> {
        val client = getClientOrNull() ?: return emptySet()
        return runCatching { client.permissionController.getGrantedPermissions() }
            .getOrDefault(emptySet())
    }

    suspend fun hasAllPermissions(): Boolean {
        val granted = getGrantedPermissions()
        return granted.containsAll(requiredPermissions)
    }

    suspend fun hasAnyPermission(): Boolean {
        val granted = getGrantedPermissions()
        return requiredPermissions.any { it in granted }
    }

    suspend fun readRecentDays(days: Long = 7): Result<HealthConnectSyncPayload> {
        val client = getClientOrNull()
            ?: return Result.failure(IllegalStateException("Health Connect indisponible sur cet appareil."))

        val granted = getGrantedPermissions()
        if (requiredPermissions.none { it in granted }) {
            return Result.failure(
                SecurityException("Autorisez Health Connect pour importer vos données Mi Fitness (Band 10 Pro).")
            )
        }

        val canReadSteps = HealthPermission.getReadPermission(StepsRecord::class) in granted
        val canReadActiveCal = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted
        val canReadTotalCal = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted
        val canReadHr = HealthPermission.getReadPermission(HeartRateRecord::class) in granted
        val canReadRhr = HealthPermission.getReadPermission(RestingHeartRateRecord::class) in granted
        val canReadSleep = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        val canReadExercise = HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted

        return runCatching {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startDay = today.minusDays(days - 1)
            val nowMillis = System.currentTimeMillis()

            val snapshots = mutableListOf<BiometricSnapshot>()
            val allWorkouts = mutableListOf<WorkoutSession>()
            var latestHrSample: Pair<Long, Int>? = null

            for (offset in 0 until days) {
                val date = startDay.plusDays(offset)
                val dayStart = date.atStartOfDay(zone).toInstant()
                val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant()
                val sleepStart = date.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
                val sleepEnd = date.atTime(15, 0).atZone(zone).toInstant()

                val stepsTotal = if (canReadSteps) {
                    runCatching {
                        client.readRecords(
                            ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.sumOf { it.count }.toInt()
                    }.getOrDefault(0)
                } else 0

                val activeCal = if (canReadActiveCal) {
                    runCatching {
                        client.readRecords(
                            ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.sumOf { it.energy.inKilocalories }.roundToInt()
                    }.getOrDefault(0)
                } else 0

                val totalCal = if (canReadTotalCal) {
                    runCatching {
                        client.readRecords(
                            ReadRecordsRequest(TotalCaloriesBurnedRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.sumOf { it.energy.inKilocalories }.roundToInt()
                    }.getOrDefault(0)
                } else 0

                val hrSamplesWithTime = if (canReadHr) {
                    runCatching {
                        client.readRecords(
                            ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.flatMap { it.samples }
                    }.getOrDefault(emptyList())
                } else emptyList()

                val hrValues = hrSamplesWithTime.map { it.beatsPerMinute.toInt() }.filter { it in 30..230 }
                val avgHr = hrValues.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                val maxHr = hrValues.maxOrNull()

                hrSamplesWithTime.maxByOrNull { it.time }?.let { sample ->
                    val ts = sample.time.toEpochMilli()
                    val bpm = sample.beatsPerMinute.toInt()
                    if (bpm in 30..230 && (latestHrSample == null || ts > latestHrSample!!.first)) {
                        latestHrSample = ts to bpm
                    }
                }

                // Read explicit Resting HR, or estimate from 10th percentile of Mi Fitness HR samples
                val explicitRhr = if (canReadRhr) {
                    runCatching {
                        client.readRecords(
                            ReadRecordsRequest(RestingHeartRateRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.map { it.beatsPerMinute.toInt() }
                            .filter { it in 30..130 }
                            .takeIf { it.isNotEmpty() }
                            ?.average()
                            ?.roundToInt()
                    }.getOrNull()
                } else null

                val restingHr = explicitRhr ?: hrValues.takeIf { it.size >= 5 }?.sorted()?.let { sorted ->
                    sorted[(sorted.size * 0.10).toInt().coerceIn(0, sorted.lastIndex)]
                }

                var sleepTotalMin = 0
                var deepMin = 0
                var remMin = 0
                if (canReadSleep) {
                    runCatching {
                        val sleepRecords = client.readRecords(
                            ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(sleepStart, sleepEnd))
                        ).records
                        sleepRecords.forEach { session ->
                            sleepTotalMin += Duration.between(session.startTime, session.endTime)
                                .toMinutes().toInt().coerceAtLeast(0)
                            session.stages.forEach { stage ->
                                val dur = Duration.between(stage.startTime, stage.endTime)
                                    .toMinutes().toInt().coerceAtLeast(0)
                                when (stage.stage) {
                                    SleepSessionRecord.STAGE_TYPE_DEEP -> deepMin += dur
                                    SleepSessionRecord.STAGE_TYPE_REM -> remMin += dur
                                }
                            }
                        }
                    }
                }

                if (canReadExercise) {
                    runCatching {
                        val exerciseRecords = client.readRecords(
                            ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records

                        exerciseRecords.forEach { ex ->
                            val durationMin = Duration.between(ex.startTime, ex.endTime)
                                .toMinutes().toInt().coerceAtLeast(1)

                            val exActiveKcal = if (canReadActiveCal) {
                                runCatching {
                                    client.readRecords(
                                        ReadRecordsRequest(
                                            ActiveCaloriesBurnedRecord::class,
                                            TimeRangeFilter.between(ex.startTime, ex.endTime)
                                        )
                                    ).records.sumOf { it.energy.inKilocalories }.roundToInt()
                                }.getOrDefault(0)
                            } else 0

                            val exHrSamples = if (canReadHr) {
                                runCatching {
                                    client.readRecords(
                                        ReadRecordsRequest(
                                            HeartRateRecord::class,
                                            TimeRangeFilter.between(ex.startTime, ex.endTime)
                                        )
                                    ).records.flatMap { it.samples }.map { it.beatsPerMinute.toInt() }
                                }.getOrDefault(emptyList())
                            } else emptyList()

                            val workoutType = mapExerciseType(ex.exerciseType)
                            val estimatedKcal = if (exActiveKcal > 0) exActiveKcal else durationMin * 7

                            allWorkouts.add(
                                WorkoutSession(
                                    date = date.toString(),
                                    type = workoutType,
                                    title = ex.title?.takeIf { it.isNotBlank() }
                                        ?: "${workoutType.displayName} (Mi Fitness)",
                                    durationMinutes = durationMin,
                                    caloriesBurned = estimatedKcal,
                                    avgHeartRate = exHrSamples.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
                                    maxHeartRate = exHrSamples.maxOrNull(),
                                    notes = ex.notes.orEmpty(),
                                    source = "MI_FITNESS",
                                    externalId = ex.metadata.id,
                                    startTimeMillis = ex.startTime.toEpochMilli(),
                                    endTimeMillis = ex.endTime.toEpochMilli()
                                )
                            )
                        }
                    }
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

            HealthConnectSyncPayload(
                snapshots = snapshots,
                workouts = allWorkouts,
                latestHeartRateBpm = latestHrSample?.second
            )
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
