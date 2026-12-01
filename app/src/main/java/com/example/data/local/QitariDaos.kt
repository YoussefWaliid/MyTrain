package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteRouteDao {
    @Query("SELECT * FROM favorite_routes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteRouteEntity>>

    @Query("SELECT * FROM favorite_routes ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestSync(): FavoriteRouteEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: FavoriteRouteEntity)

    @Query("DELETE FROM favorite_routes WHERE startStationId = :startId AND endStationId = :endId")
    suspend fun deleteRoute(startId: String, endId: String)

    @Query("SELECT COUNT(*) FROM favorite_routes")
    suspend fun count(): Int
}

@Dao
interface TripHistoryDao {
    @Query("SELECT * FROM trip_history ORDER BY lastSearchedAt DESC LIMIT 15")
    fun observeRecent(): Flow<List<TripHistoryEntity>>

    @Query("SELECT * FROM trip_history ORDER BY searchCount DESC, lastSearchedAt DESC LIMIT 6")
    fun observeFrequent(): Flow<List<TripHistoryEntity>>

    @Query("SELECT * FROM trip_history WHERE startStationId = :startId AND endStationId = :endId LIMIT 1")
    suspend fun findByRoute(startId: String, endId: String): TripHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TripHistoryEntity)

    @Query("DELETE FROM trip_history")
    suspend fun clearAll()
}

@Dao
interface DelayReportDao {
    @Query("SELECT * FROM delay_reports WHERE reportedAt >= :sinceEpochMs ORDER BY reportedAt DESC")
    fun observeRecentReports(sinceEpochMs: Long): Flow<List<DelayReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: DelayReportEntity): Long

    @Query("UPDATE delay_reports SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Query("DELETE FROM delay_reports WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScheduledAlarmDao {
    @Query("SELECT * FROM scheduled_alarms WHERE isActive = 1 ORDER BY triggerEpochMs ASC")
    fun observeActiveAlarms(): Flow<List<ScheduledAlarmEntity>>

    @Query("SELECT * FROM scheduled_alarms WHERE isActive = 1")
    suspend fun getActiveAlarmsSync(): List<ScheduledAlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: ScheduledAlarmEntity): Long

    @Query("DELETE FROM scheduled_alarms WHERE trainId = :trainId AND stationId = :stationId")
    suspend fun deleteByTrainAndStation(trainId: String, stationId: String)

    @Query("DELETE FROM scheduled_alarms WHERE id = :id")
    suspend fun deleteById(id: Long)
}
