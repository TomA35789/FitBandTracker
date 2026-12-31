package com.fitbandtracker.app.data.repository

import com.fitbandtracker.app.data.local.dao.BiometricDao
import com.fitbandtracker.app.data.local.entity.BiometricSnapshotEntity
import com.fitbandtracker.app.domain.model.BiometricSnapshot
import com.fitbandtracker.app.domain.repository.BiometricRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BiometricRepositoryImpl @Inject constructor(
    private val biometricDao: BiometricDao
) : BiometricRepository {

    override fun observeSnapshotForDate(date: String): Flow<BiometricSnapshot?> =
        biometricDao.observeForDate(date).map { it?.toDomain() }

    override fun observeSnapshotsInRange(startDate: String, endDate: String): Flow<List<BiometricSnapshot>> =
        biometricDao.observeInRange(startDate, endDate).map { list -> list.map { it.toDomain() } }

    override suspend fun getSnapshotForDate(date: String): BiometricSnapshot? =
        biometricDao.getForDate(date)?.toDomain()

    override suspend fun getSnapshotsInRange(startDate: String, endDate: String): List<BiometricSnapshot> =
        biometricDao.getInRange(startDate, endDate).map { it.toDomain() }

    override suspend fun saveSnapshot(snapshot: BiometricSnapshot) =
        biometricDao.upsert(snapshot.toEntity())

    private fun BiometricSnapshotEntity.toDomain() = BiometricSnapshot(
        date = date,
        steps = steps,
        activeCalories = activeCalories,
        totalCalories = totalCalories,
        avgHeartRate = avgHeartRate,
        minHeartRate = minHeartRate,
        restingHeartRate = restingHeartRate,
        maxHeartRate = maxHeartRate,
        latestHeartRateBpm = latestHeartRateBpm,
        latestHeartRateTimeMillis = latestHeartRateTimeMillis,
        heartRateSamplesCount24h = heartRateSamplesCount24h,
        heartRateSparkline = heartRateSparklineCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() },
        sleepDurationMinutes = sleepDurationMinutes,
        deepSleepMinutes = deepSleepMinutes,
        remSleepMinutes = remSleepMinutes,
        lastSyncedMillis = lastSyncedMillis
    )

    private fun BiometricSnapshot.toEntity() = BiometricSnapshotEntity(
        date = date,
        steps = steps,
        activeCalories = activeCalories,
        totalCalories = totalCalories,
        avgHeartRate = avgHeartRate,
        minHeartRate = minHeartRate,
        restingHeartRate = restingHeartRate,
        maxHeartRate = maxHeartRate,
        latestHeartRateBpm = latestHeartRateBpm,
        latestHeartRateTimeMillis = latestHeartRateTimeMillis,
        heartRateSamplesCount24h = heartRateSamplesCount24h,
        heartRateSparklineCsv = heartRateSparkline.joinToString(","),
        sleepDurationMinutes = sleepDurationMinutes,
        deepSleepMinutes = deepSleepMinutes,
        remSleepMinutes = remSleepMinutes,
        lastSyncedMillis = lastSyncedMillis
    )
}
