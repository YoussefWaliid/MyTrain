package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "favorite_routes",
    indices = [Index(value = ["startStationId", "endStationId"], unique = true)]
)
data class FavoriteRouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startStationId: String,
    val endStationId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trip_history",
    indices = [Index(value = ["startStationId", "endStationId"], unique = true)]
)
data class TripHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startStationId: String,
    val endStationId: String,
    val lastTrainId: String? = null,
    val searchCount: Int = 1,
    val lastSearchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "delay_reports")
data class DelayReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainId: String,
    val stationId: String,
    val statusTag: String,
    val delayMinutes: Int,
    val note: String,
    val reportedAt: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)

@Entity(
    tableName = "scheduled_alarms",
    indices = [Index(value = ["trainId", "stationId"], unique = true)]
)
data class ScheduledAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainId: String,
    val stationId: String,
    val destinationId: String,
    val departureTime24: String,
    val leadMinutes: Int,
    val triggerEpochMs: Long,
    val isActive: Boolean = true
)
