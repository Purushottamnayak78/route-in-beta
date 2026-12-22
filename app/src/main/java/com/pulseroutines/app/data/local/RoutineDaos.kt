package com.pulseroutines.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines ORDER BY createdAtMillis DESC")
    suspend fun getAllOnce(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RoutineEntity): Long

    @Update
    suspend fun update(entity: RoutineEntity)

    @Query("UPDATE routines SET lastTriggeredMillis = :timestamp WHERE id = :id")
    suspend fun updateLastTriggered(id: Long, timestamp: Long)

    @Delete
    suspend fun delete(entity: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM routines")
    suspend fun deleteAll()
}

@Dao
interface ExecutionLogDao {
    @Insert
    suspend fun insert(entry: ExecutionLogEntity)

    @Query("SELECT * FROM execution_logs ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<ExecutionLogEntity>>

    @Query("DELETE FROM execution_logs")
    suspend fun clearAll()
}

@Dao
interface ChangeHistoryDao {
    @Insert
    suspend fun insert(entry: ChangeHistoryEntity): Long

    @Query("SELECT * FROM change_history ORDER BY timestampMillis DESC LIMIT 80")
    fun observeRecent(): Flow<List<ChangeHistoryEntity>>

    @Query("UPDATE change_history SET isUndone = 1 WHERE id = :id")
    suspend fun markUndone(id: Long)

    @Query("DELETE FROM change_history")
    suspend fun clearAll()
}
