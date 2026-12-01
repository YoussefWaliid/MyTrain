package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteRouteEntity::class,
        TripHistoryEntity::class,
        DelayReportEntity::class,
        ScheduledAlarmEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QitariDatabase : RoomDatabase() {
    abstract fun favoriteRouteDao(): FavoriteRouteDao
    abstract fun tripHistoryDao(): TripHistoryDao
    abstract fun delayReportDao(): DelayReportDao
    abstract fun scheduledAlarmDao(): ScheduledAlarmDao

    companion object {
        @Volatile
        private var INSTANCE: QitariDatabase? = null

        fun getInstance(context: Context): QitariDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QitariDatabase::class.java,
                    "qitari_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
