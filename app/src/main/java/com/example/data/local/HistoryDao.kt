package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM tool_history ORDER BY timestampMillis DESC LIMIT 100")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM tool_history WHERE toolId = :toolId ORDER BY timestampMillis DESC LIMIT 20")
    fun observeByTool(toolId: String): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HistoryEntity)

    @Query("DELETE FROM tool_history WHERE toolId = :toolId")
    suspend fun deleteByTool(toolId: String)

    @Query("DELETE FROM tool_history")
    suspend fun clearAll()
}
