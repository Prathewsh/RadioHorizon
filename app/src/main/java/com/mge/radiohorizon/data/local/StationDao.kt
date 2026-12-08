package com.mge.radiohorizon.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StationDao {
    @Query("SELECT * FROM favorite_stations")
    fun getAllFavorites(): Flow<List<StationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(station: StationEntity)

    @Delete
    suspend fun deleteFavorite(station: StationEntity)

    @Query("SELECT EXISTS(SELECT * FROM favorite_stations WHERE stationuuid = :uuid)")
    suspend fun isFavorite(uuid: String): Boolean

    @Query("DELETE FROM favorite_stations")
    suspend fun clearFavorites()
}
