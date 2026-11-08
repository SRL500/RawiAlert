package com.rawialert.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.rawialert.data.local.dao.CorridorDao
import com.rawialert.data.local.dao.DisruptionDao
import com.rawialert.data.local.dao.JourneyDao
import com.rawialert.data.local.dao.StationDao
import com.rawialert.data.local.dao.StoppingPatternDao
import com.rawialert.data.local.entity.ActiveJourneyEntity
import com.rawialert.data.local.entity.CorridorEntity
import com.rawialert.data.local.entity.CorridorStationEntity
import com.rawialert.data.local.entity.DisruptionEntity
import com.rawialert.data.local.entity.StationEntity
import com.rawialert.data.local.entity.StoppingPatternEntity

@Database(
    entities = [
        StationEntity::class,
        CorridorEntity::class,
        CorridorStationEntity::class,
        StoppingPatternEntity::class,
        ActiveJourneyEntity::class,
        DisruptionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RawiAlertDatabase : RoomDatabase() {

    abstract fun stationDao(): StationDao
    abstract fun corridorDao(): CorridorDao
    abstract fun stoppingPatternDao(): StoppingPatternDao
    abstract fun journeyDao(): JourneyDao
    abstract fun disruptionDao(): DisruptionDao

    companion object {
        @Volatile
        private var INSTANCE: RawiAlertDatabase? = null

        fun getInstance(context: Context): RawiAlertDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RawiAlertDatabase::class.java,
                    "rawialert_mumbai_railway.db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
