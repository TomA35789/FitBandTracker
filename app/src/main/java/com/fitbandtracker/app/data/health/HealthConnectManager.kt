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
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectDiagnostics(
    val availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val isMiFitnessInstalled: Boolean = false,
    val grantedCount: Int = 0,
    val totalPermissionsCount: Int = 7,
    val hasHeartRatePermission: Boolean = false,
    val hasStepsPermission: Boolean = false,
    val hasCaloriesPermission: Boolean = false,
    val hasSleepPermission: Boolean = false,
    val hasExercisePermission: Boolean = false,
    val heartRateSamples24h: Int = 0,
    val latestHeartRateBpm: Int? = null,
    val latestHeartRateTimeMillis: Long? = null
)

data class HealthConnectSyncPayload(
    val snapshots: List<BiometricSnapshot>,
    val workouts: List<WorkoutSession>,
    val heartRateSamples24h: Int = 0,
    val latestHeartRateBpm: Int? = null,
    val latestHeartRateTimeMillis: Long? = null
)

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val MI_FITNESS_PACKAGES = listOf("com.mi.health", "com.xiaomi.wearable")
        private const val MAX_SPARKLINE_POINTS = 32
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

    suspend fun hasAnyPermission(): Boolean {
        val granted = getGrantedPermissions()
        return requiredPermissions.any { it in granted }
    }

    suspend fun collectDiagnostics(
        latestSnapshot: BiometricSnapshot?
    ): HealthConnectDiagnostics {
        val avail = checkAvailability()
        val granted = getGrantedPermissions()
        val hrPerm = HealthPermission.getReadPermission(HeartRateRecord::class) in granted
        val stepsPerm = HealthPermission.getReadPermission(StepsRecord::class) in granted
        val calPerm = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted ||
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in granted
        val sleepPerm = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        val exPerm = HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted

        return HealthConnectDiagnostics(
            availability = avail,
            isMiFitnessInstalled = isMiFitnessInstalled(),
            grantedCount = requiredPermissions.count { it in granted },
            totalPermissionsCount = requiredPermissions.size,
            hasHeartRatePermission = hrPerm,
            hasStepsPermission = stepsPerm,
            hasCaloriesPermission = calPerm,
            hasSleepPermission = sleepPerm,
            hasExercisePermission = exPerm,
            heartRateSamples24h = latestSnapshot?.heartRateSamplesCount24h ?: 0,
            latestHeartRateBpm = latestSnapshot?.latestHeartRateBpm,
            latestHeartRateTimeMillis = latestSnapshot?.latestHeartRateTimeMillis
        )
    }

    /**
     * Reads paginated HeartRateRecord samples across an arbitrary window so 5-minute periodic
     * batches from Xiaomi Mi Fitness (and high-frequency workout batches) are never truncated.
     */
    private suspend fun readAllHeartRateSamples(
        client: HealthConnectClient,
        start: Instant,
        end: Instant
    ): List<Pair<Long, Int>> {
        val samples = mutableListOf<Pair<Long, Int>>()
        var pageToken: String? = null
        var pages = 0
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageToken = pageToken
                )
            )
            response.records.forEach { record ->
                record.samples.forEach { s ->
                    val bpm = s.beatsPerMinute.toInt()
                    if (bpm in 30..230) {
                        samples.add(s.time.toEpochMilli() to bpm)
                    }
                }
            }
            pageToken = response.pageToken
            pages++
        } while (pageToken != null && pages < 12)
        return samples.sortedBy { it.first }
    }

    private fun downsampleSparkline(samples: List<Pair<Long, Int>>): List<Int> {
        if (samples.isEmpty()) return emptyList()
        if (samples.size <= MAX_SPARKLINE_POINTS) return samples.map { it.second }
        val bucketSize = samples.size.toDouble() / MAX_SPARKLINE_POINTS.toDouble()
        return (0 until MAX_SPARKLINE_POINTS).map { idx ->
            val from = (idx * bucketSize).toInt().coerceIn(0, samples.lastIndex)
            val to = (((idx + 1) * bucketSize).toInt()).coerceIn(from + 1, samples.size)
            samples.subList(from, to).map { it.second }.average().roundToInt()
        }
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
            val now = Instant.now()
            val today = LocalDate.now(zone)
            val startDay = today.minusDays(days - 1)
            val nowMillis = now.toEpochMilli()

            // Hybrid rolling 24-hour Heart Rate read (crucial for Xiaomi Mi Fitness 5-min periodic batches!)
            val rolling24hStart = now.minus(24, ChronoUnit.HOURS)
            val rolling24hSamples = if (canReadHr) {
                runCatching { readAllHeartRateSamples(client, rolling24hStart, now) }
                    .getOrDefault(emptyList())
            } else emptyList()

            val rolling24hAggregate = if (canReadHr) {
                runCatching {
                    client.aggregate(
                        AggregateRequest(
                            metrics = setOf(
                                HeartRateRecord.BPM_AVG,
                                HeartRateRecord.BPM_MIN,
                                HeartRateRecord.BPM_MAX
                            ),
                            timeRangeFilter = TimeRangeFilter.between(rolling24hStart, now)
                        )
                    )
                }.getOrNull()
            } else null

            val latest24hSample = rolling24hSamples.lastOrNull()
            val rolling24hSparkline = downsampleSparkline(rolling24hSamples)
            val rolling24hCount = rolling24hSamples.size

            val snapshots = mutableListOf<BiometricSnapshot>()
            val allWorkouts = mutableListOf<WorkoutSession>()

            for (offset in 0 until days) {
                val date = startDay.plusDays(offset)
                val isToday = date == today
                val dayStart = date.atStartOfDay(zone).toInstant()
                val dayEnd = if (isToday) now else date.plusDays(1).atStartOfDay(zone).toInstant()
                val sleepStart = date.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
                val sleepEnd = date.atTime(15, 0).atZone(zone).toInstant()

                // Steps via aggregate (avoids double-counting overlapping sources) with readRecords fallback
                val stepsTotal = if (canReadSteps) {
                    val aggSteps = runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(StepsRecord.COUNT_TOTAL),
                                timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                            )
                        )[StepsRecord.COUNT_TOTAL]?.toInt()
                    }.getOrNull()
                    aggSteps ?: runCatching {
                        client.readRecords(
                            ReadRecordsRequest(StepsRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.sumOf { it.count }.toInt()
                    }.getOrDefault(0)
                } else 0

                val activeCal = if (canReadActiveCal) {
                    val aggActive = runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                                timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                            )
                        )[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.roundToInt()
                    }.getOrNull()
                    aggActive ?: runCatching {
                        client.readRecords(
                            ReadRecordsRequest(ActiveCaloriesBurnedRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.sumOf { it.energy.inKilocalories }.roundToInt()
                    }.getOrDefault(0)
                } else 0

                val totalCal = if (canReadTotalCal) {
                    val aggTotal = runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL),
                                timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                            )
                        )[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories?.roundToInt()
                    }.getOrNull()
                    aggTotal ?: runCatching {
                        client.readRecords(
                            ReadRecordsRequest(TotalCaloriesBurnedRecord::class, TimeRangeFilter.between(dayStart, dayEnd))
                        ).records.sumOf { it.energy.inKilocalories }.roundToInt()
                    }.getOrDefault(0)
                } else 0

                // Heart Rate for this day — for today, merge with rolling 24h & aggregate so 5-min batches always appear!
                val dayHrSamples = if (canReadHr) {
                    if (isToday) {
                        val todayStartMs = dayStart.toEpochMilli()
                        val todayOnly = rolling24hSamples.filter { it.first >= todayStartMs }
                        todayOnly.ifEmpty { rolling24hSamples }
                    } else {
                        runCatching { readAllHeartRateSamples(client, dayStart, dayEnd) }
                            .getOrDefault(emptyList())
                    }
                } else emptyList()

                val hrValues = dayHrSamples.map { it.second }
                val dayAgg = if (canReadHr && !isToday) {
                    runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = setOf(
                                    HeartRateRecord.BPM_AVG,
                                    HeartRateRecord.BPM_MIN,
                                    HeartRateRecord.BPM_MAX
                                ),
                                timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                            )
                        )
                    }.getOrNull()
                } else if (isToday) {
                    rolling24hAggregate
                } else null

                val avgHr = hrValues.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
                    ?: dayAgg?.get(HeartRateRecord.BPM_AVG)?.toInt()
                val minHr = hrValues.minOrNull()
                    ?: dayAgg?.get(HeartRateRecord.BPM_MIN)?.toInt()
                val maxHr = hrValues.maxOrNull()
                    ?: dayAgg?.get(HeartRateRecord.BPM_MAX)?.toInt()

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

                // Estimate Resting HR cleanly from 10th percentile of 5-min samples (or minHr) if Mi Fitness doesn't write explicit RHR
                val restingHr = explicitRhr
                    ?: hrValues.takeIf { it.size >= 5 }?.sorted()?.let { sorted ->
                        sorted[(sorted.size * 0.10).toInt().coerceIn(0, sorted.lastIndex)]
                    }
                    ?: minHr

                val latestSampleForDay = if (isToday) latest24hSample else dayHrSamples.lastOrNull()
                val latestBpmForDay = latestSampleForDay?.second ?: avgHr
                val latestTimeForDay = latestSampleForDay?.first ?: if (latestBpmForDay != null) nowMillis else null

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
                                runCatching { readAllHeartRateSamples(client, ex.startTime, ex.endTime) }
                                    .getOrDefault(emptyList())
                                    .map { it.second }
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
                        minHeartRate = minHr,
                        restingHeartRate = restingHr,
                        maxHeartRate = maxHr,
                        latestHeartRateBpm = latestBpmForDay,
                        latestHeartRateTimeMillis = latestTimeForDay,
                        heartRateSamplesCount24h = if (isToday) rolling24hCount else dayHrSamples.size,
                        heartRateSparkline = if (isToday) rolling24hSparkline else downsampleSparkline(dayHrSamples),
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
                heartRateSamples24h = rolling24hCount,
                latestHeartRateBpm = latest24hSample?.second ?: rolling24hAggregate?.get(HeartRateRecord.BPM_AVG)?.toInt(),
                latestHeartRateTimeMillis = latest24hSample?.first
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
