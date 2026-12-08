package com.mge.radiohorizon.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM listening_history ORDER BY timestamp DESC LIMIT 50")
    fun getRecentHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToHistory(station: HistoryEntity)

    @Delete
    suspend fun removeFromHistory(station: HistoryEntity)

    @Query("DELETE FROM listening_history")
    suspend fun clearHistory()
}
