package com.fitbandtracker.app.data.repository

import com.fitbandtracker.app.data.local.dao.WaterDao
import com.fitbandtracker.app.data.local.entity.WaterLogEntity
import com.fitbandtracker.app.domain.model.WaterLog
import com.fitbandtracker.app.domain.repository.HydrationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HydrationRepositoryImpl @Inject constructor(
    private val waterDao: WaterDao
) : HydrationRepository {

    override fun observeWaterLogsForDate(date: String): Flow<List<WaterLog>> =
        waterDao.observeForDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeTotalWaterForDate(date: String): Flow<Int> =
        waterDao.observeTotalForDate(date)

    override fun observeWaterLogsInRange(startDate: String, endDate: String): Flow<List<WaterLog>> =
        waterDao.observeInRange(startDate, endDate).map { list -> list.map { it.toDomain() } }

    override suspend fun getTotalWaterForDate(date: String): Int =
        waterDao.getTotalForDate(date)

    override suspend fun getWaterLogsInRange(startDate: String, endDate: String): List<WaterLog> =
        waterDao.getInRange(startDate, endDate).map { it.toDomain() }

    override suspend fun addWater(date: String, amountMl: Int): Long =
        waterDao.insert(WaterLogEntity(date = date, amountMl = amountMl))

    override suspend fun deleteWaterLog(id: Long) =
        waterDao.delete(id)

    private fun WaterLogEntity.toDomain() = WaterLog(
        id = id,
        date = date,
        amountMl = amountMl,
        timestampMillis = timestampMillis
    )
}
