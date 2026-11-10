package com.rawialert.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rawialert.data.local.entity.ActiveJourneyEntity
import com.rawialert.data.local.entity.CorridorEntity
import com.rawialert.data.local.entity.CorridorStationEntity
import com.rawialert.data.local.entity.DisruptionEntity
import com.rawialert.data.local.entity.ServiceSummary
import com.rawialert.data.local.entity.StationEntity
import com.rawialert.data.local.entity.StoppingPatternEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {
    @Query("SELECT * FROM stations ORDER BY nameEn ASC")
    fun getAllStations(): Flow<List<StationEntity>>

    @Query("SELECT * FROM stations WHERE stationCode = :code LIMIT 1")
    suspend fun getStationByCode(code: String): StationEntity?

    @Query("SELECT * FROM stations WHERE isJunction = 1")
    fun getJunctionStations(): Flow<List<StationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStations(stations: List<StationEntity>)

    @Query("SELECT COUNT(*) FROM stations")
    suspend fun getCount(): Int
}

@Dao
interface CorridorDao {
    @Query("SELECT * FROM corridors")
    fun getAllCorridors(): Flow<List<CorridorEntity>>

    @Query("SELECT * FROM corridor_stations WHERE corridorId = :corridorId ORDER BY sequence ASC")
    suspend fun getCorridorStations(corridorId: String): List<CorridorStationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCorridors(corridors: List<CorridorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCorridorStations(corridorStations: List<CorridorStationEntity>)
}

@Dao
interface StoppingPatternDao {
    @Query("SELECT * FROM stopping_patterns WHERE serviceCode = :serviceCode")
    suspend fun getPatternForService(serviceCode: String): List<StoppingPatternEntity>

    @Query("SELECT DISTINCT serviceCode, serviceName, corridorId, serviceType, direction FROM stopping_patterns")
    suspend fun getDistinctServices(): List<ServiceSummary>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPatterns(patterns: List<StoppingPatternEntity>)
}

@Dao
interface JourneyDao {
    @Query("SELECT * FROM active_journeys WHERE status = 'IN_PROGRESS' ORDER BY startTime DESC LIMIT 1")
    fun getActiveJourney(): Flow<ActiveJourneyEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJourney(journey: ActiveJourneyEntity)

    @Update
    suspend fun updateJourney(journey: ActiveJourneyEntity)

    @Query("UPDATE active_journeys SET status = :status WHERE journeyId = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("SELECT * FROM active_journeys ORDER BY startTime DESC")
    fun getJourneyHistory(): Flow<List<ActiveJourneyEntity>>
}

@Dao
interface DisruptionDao {
    @Query("SELECT * FROM disruptions ORDER BY timestamp DESC")
    fun getAllDisruptions(): Flow<List<DisruptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDisruptions(disruptions: List<DisruptionEntity>)

    @Query("DELETE FROM disruptions")
    suspend fun clearAll()
}
