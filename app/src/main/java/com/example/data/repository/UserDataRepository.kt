package com.example.data.repository

import com.example.data.local.DelayReportDao
import com.example.data.local.DelayReportEntity
import com.example.data.local.FavoriteRouteDao
import com.example.data.local.FavoriteRouteEntity
import com.example.data.local.ScheduledAlarmDao
import com.example.data.local.ScheduledAlarmEntity
import com.example.data.local.TripHistoryDao
import com.example.data.local.TripHistoryEntity
import com.example.model.DelayStatusTag
import kotlinx.coroutines.flow.Flow

/**
 * Pluggable remote backend interface for community delay reports.
 * Replace NoOpDelayReportRemoteDataSource with an HTTP/Firebase implementation when ready.
 */
interface DelayReportRemoteDataSource {
    suspend fun pushReport(report: DelayReportEntity): Boolean
}

class NoOpDelayReportRemoteDataSource : DelayReportRemoteDataSource {
    override suspend fun pushReport(report: DelayReportEntity): Boolean = false
}

class UserDataRepository(
    private val favoriteDao: FavoriteRouteDao,
    private val historyDao: TripHistoryDao,
    private val delayReportDao: DelayReportDao,
    private val alarmDao: ScheduledAlarmDao,
    private val remoteDelaySource: DelayReportRemoteDataSource = NoOpDelayReportRemoteDataSource()
) {
    val favorites: Flow<List<FavoriteRouteEntity>> = favoriteDao.observeAll()
    val recentHistory: Flow<List<TripHistoryEntity>> = historyDao.observeRecent()
    val frequentTrips: Flow<List<TripHistoryEntity>> = historyDao.observeFrequent()
    val activeAlarms: Flow<List<ScheduledAlarmEntity>> = alarmDao.observeActiveAlarms()

    fun observeRecentDelayReports(): Flow<List<DelayReportEntity>> {
        val twelveHoursAgo = System.currentTimeMillis() - 12 * 60 * 60 * 1000L
        return delayReportDao.observeRecentReports(twelveHoursAgo)
    }

    suspend fun toggleFavorite(startId: String, endId: String, currentlySaved: Boolean): Boolean {
        return if (currentlySaved) {
            favoriteDao.deleteRoute(startId, endId)
            false
        } else {
            if (favoriteDao.count() >= 10) return false
            favoriteDao.insert(FavoriteRouteEntity(startStationId = startId, endStationId = endId))
            true
        }
    }

    suspend fun getLatestFavoriteSync(): FavoriteRouteEntity? = favoriteDao.getLatestSync()

    suspend fun recordTripSearch(startId: String, endId: String, trainId: String? = null) {
        val existing = historyDao.findByRoute(startId, endId)
        val updated = if (existing != null) {
            existing.copy(
                searchCount = existing.searchCount + 1,
                lastTrainId = trainId ?: existing.lastTrainId,
                lastSearchedAt = System.currentTimeMillis()
            )
        } else {
            TripHistoryEntity(
                startStationId = startId,
                endStationId = endId,
                lastTrainId = trainId
            )
        }
        historyDao.upsert(updated)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }

    suspend fun submitDelayReport(
        trainId: String,
        stationId: String,
        statusTag: DelayStatusTag,
        delayMinutes: Int,
        note: String
    ) {
        val entity = DelayReportEntity(
            trainId = trainId,
            stationId = stationId,
            statusTag = statusTag.name,
            delayMinutes = delayMinutes.coerceIn(0, 180),
            note = note.trim().take(180)
        )
        val insertedId = delayReportDao.insert(entity)
        val synced = runCatching { remoteDelaySource.pushReport(entity.copy(id = insertedId)) }
            .getOrDefault(false)
        if (synced) {
            delayReportDao.markSynced(insertedId)
        }
    }

    suspend fun saveAlarm(alarm: ScheduledAlarmEntity): Long = alarmDao.upsert(alarm)

    suspend fun removeAlarm(trainId: String, stationId: String) {
        alarmDao.deleteByTrainAndStation(trainId, stationId)
    }

    suspend fun removeAlarmById(id: Long) {
        alarmDao.deleteById(id)
    }

    suspend fun getActiveAlarmsSync(): List<ScheduledAlarmEntity> = alarmDao.getActiveAlarmsSync()
}
