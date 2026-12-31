package com.fitbandtracker.app.data.repository

import com.fitbandtracker.app.data.local.dao.WorkoutDao
import com.fitbandtracker.app.data.local.entity.StrengthSetEntity
import com.fitbandtracker.app.data.local.entity.WorkoutSessionEntity
import com.fitbandtracker.app.domain.model.StrengthSet
import com.fitbandtracker.app.domain.model.WorkoutSession
import com.fitbandtracker.app.domain.model.WorkoutType
import com.fitbandtracker.app.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepositoryImpl @Inject constructor(
    private val workoutDao: WorkoutDao
) : WorkoutRepository {

    override fun observeAllWorkouts(): Flow<List<WorkoutSession>> =
        workoutDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeWorkoutsForDate(date: String): Flow<List<WorkoutSession>> =
        workoutDao.observeForDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeWorkoutsInRange(startDate: String, endDate: String): Flow<List<WorkoutSession>> =
        workoutDao.observeInRange(startDate, endDate).map { list -> list.map { it.toDomain() } }

    override suspend fun getWorkoutsForDate(date: String): List<WorkoutSession> =
        workoutDao.getForDate(date).map { it.toDomain() }

    override suspend fun getWorkoutsInRange(startDate: String, endDate: String): List<WorkoutSession> =
        workoutDao.getInRange(startDate, endDate).map { it.toDomain() }

    override suspend fun insertWorkout(session: WorkoutSession): Long =
        workoutDao.insertWorkout(session.toEntity())

    override suspend fun upsertHealthConnectWorkout(session: WorkoutSession): Boolean {
        val extId = session.externalId
        if (!extId.isNullOrBlank()) {
            val existing = workoutDao.getByExternalId(extId)
            if (existing != null) {
                workoutDao.insertWorkout(session.toEntity().copy(id = existing.id))
                return false
            }
        }
        workoutDao.insertWorkout(session.toEntity())
        return true
    }

    override suspend fun deleteWorkout(id: Long) =
        workoutDao.deleteWorkout(id)

    override fun observeSetsForWorkout(workoutId: Long): Flow<List<StrengthSet>> =
        workoutDao.observeSetsForWorkout(workoutId).map { list -> list.map { it.toDomain() } }

    override suspend fun addStrengthSet(set: StrengthSet): Long =
        workoutDao.insertSet(set.toEntity())

    override suspend fun deleteStrengthSet(id: Long) =
        workoutDao.deleteSet(id)

    override suspend fun getPreviousSessionSetsForExercise(
        exerciseName: String,
        beforeDate: String
    ): List<StrengthSet> =
        workoutDao.getPreviousSessionSetsForExercise(exerciseName, beforeDate).map { it.toDomain() }

    override suspend fun getDistinctExerciseNames(): List<String> =
        workoutDao.getDistinctExerciseNames()

    private fun WorkoutSessionEntity.toDomain() = WorkoutSession(
        id = id,
        date = date,
        type = runCatching { WorkoutType.valueOf(type) }.getOrDefault(WorkoutType.OTHER),
        title = title,
        durationMinutes = durationMinutes,
        caloriesBurned = caloriesBurned,
        avgHeartRate = avgHeartRate,
        maxHeartRate = maxHeartRate,
        zone1Minutes = zone1Minutes,
        zone2Minutes = zone2Minutes,
        zone3Minutes = zone3Minutes,
        zone4Minutes = zone4Minutes,
        zone5Minutes = zone5Minutes,
        notes = notes,
        source = source,
        externalId = externalId,
        startTimeMillis = startTimeMillis,
        endTimeMillis = endTimeMillis
    )

    private fun WorkoutSession.toEntity() = WorkoutSessionEntity(
        id = id,
        date = date,
        type = type.name,
        title = title,
        durationMinutes = durationMinutes,
        caloriesBurned = caloriesBurned,
        avgHeartRate = avgHeartRate,
        maxHeartRate = maxHeartRate,
        zone1Minutes = zone1Minutes,
        zone2Minutes = zone2Minutes,
        zone3Minutes = zone3Minutes,
        zone4Minutes = zone4Minutes,
        zone5Minutes = zone5Minutes,
        notes = notes,
        source = source,
        externalId = externalId,
        startTimeMillis = startTimeMillis,
        endTimeMillis = endTimeMillis
    )

    private fun StrengthSetEntity.toDomain() = StrengthSet(
        id = id,
        workoutId = workoutId,
        date = date,
        exerciseName = exerciseName,
        setNumber = setNumber,
        weightKg = weightKg,
        reps = reps,
        timestampMillis = timestampMillis
    )

    private fun StrengthSet.toEntity() = StrengthSetEntity(
        id = id,
        workoutId = workoutId,
        date = date,
        exerciseName = exerciseName,
        setNumber = setNumber,
        weightKg = weightKg,
        reps = reps,
        timestampMillis = timestampMillis
    )
}
